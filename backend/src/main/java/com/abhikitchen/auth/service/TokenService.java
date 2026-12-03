package com.abhikitchen.auth.service;

import com.abhikitchen.auth.domain.RefreshToken;
import com.abhikitchen.auth.repository.RefreshTokenRepository;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.users.ContactChannel;
import com.abhikitchen.users.service.AccountDeleted;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private static final String ISSUER = "abhi-kitchen";
    private static final String TYPE = "typ_use";
    private static final String ACCESS = "access";
    private static final String REGISTRATION = "registration";

    private final RefreshTokenRepository refreshTokens;
    private final UserAccounts accounts;
    private final AuthProperties settings;
    private final JwtEncoder encoder;
    private final JwtDecoder accessDecoder;
    private final JwtDecoder registrationDecoder;
    private final SecureRandom random = new SecureRandom();

    TokenService(RefreshTokenRepository refreshTokens, UserAccounts accounts, AuthProperties settings) {
        this.refreshTokens = refreshTokens;
        this.accounts = accounts;
        this.settings = settings;
        SecretKey key = Keys.hmac(settings.jwtSecret(), "JWT_SECRET");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.accessDecoder = decoder(key, ACCESS);
        this.registrationDecoder = decoder(key, REGISTRATION);
    }

    private static JwtDecoder decoder(SecretKey key, String use) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> typed = new JwtClaimValidator<String>(TYPE, use::equals);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(ISSUER), typed));
        return decoder;
    }

    /** Accepts access tokens only. */
    public JwtDecoder accessTokenDecoder() {
        return accessDecoder;
    }

    public Tokens issue(UserAccount account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken entry = new RefreshToken();
        entry.setUserId(account.id());
        entry.setTokenHash(sha256(refresh));
        entry.setExpiresAt(Instant.now().plus(settings.refreshTokenTtl()));
        refreshTokens.save(entry);
        String access = sign(JwtClaimsSet.builder().subject(account.id().toString()).claim(TYPE, ACCESS),
                settings.accessTokenTtl());
        return new Tokens(access, refresh, settings.accessTokenTtl(), settings.refreshTokenTtl());
    }

    /** Replaces the refresh token. Presenting an already replaced one signs the account out everywhere. */
    public Tokens refresh(String refreshToken) {
        RefreshToken entry = refreshTokens.findByTokenHash(sha256(refreshToken)).orElseThrow(TokenService::signedOut);
        if (entry.getRotatedAt() != null) {
            refreshTokens.revokeAll(entry.getUserId(), Instant.now());
            throw signedOut();
        }
        if (entry.getRevokedAt() != null || entry.getExpiresAt().isBefore(Instant.now())) {
            throw signedOut();
        }
        UserAccount account = accounts.findById(entry.getUserId())
                .filter(UserAccount::active)
                .orElseThrow(TokenService::signedOut);
        if (refreshTokens.rotate(entry.getId(), Instant.now()) == 0) {
            refreshTokens.revokeAll(entry.getUserId(), Instant.now());
            throw signedOut();
        }
        return issue(account);
    }

    public void logout(String refreshToken) {
        refreshTokens.revoke(sha256(refreshToken), Instant.now());
    }

    public String registrationToken(RegistrationClaim claim) {
        return sign(JwtClaimsSet.builder().subject(claim.destination()).claim(TYPE, REGISTRATION)
                .claim("channel", claim.channel().name()), settings.registrationTokenTtl());
    }

    public RegistrationClaim readRegistrationToken(String token) {
        try {
            Jwt jwt = registrationDecoder.decode(token);
            return new RegistrationClaim(ContactChannel.valueOf(jwt.getClaimAsString("channel")), jwt.getSubject());
        } catch (JwtException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REGISTRATION_EXPIRED",
                    "Please verify your code again to finish signing up");
        }
    }

    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        refreshTokens.revokeAll(event.userId(), Instant.now());
    }

    private String sign(JwtClaimsSet.Builder claims, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet set = claims.issuer(ISSUER).issuedAt(now).expiresAt(now.plus(ttl))
                .id(UUID.randomUUID().toString()).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), set))
                .getTokenValue();
    }

    private static ApiException signedOut() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Please sign in again");
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
