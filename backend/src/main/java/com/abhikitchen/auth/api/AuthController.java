package com.abhikitchen.auth.api;

import com.abhikitchen.auth.service.AuthService;
import com.abhikitchen.auth.service.OtpService;
import com.abhikitchen.auth.service.TokenService;
import com.abhikitchen.auth.service.Tokens;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final AuthService auth;
    private final OtpService otp;
    private final TokenService tokens;
    private final UserAccounts accounts;
    private final SessionResponses responses;

    AuthController(AuthService auth, OtpService otp, TokenService tokens, UserAccounts accounts,
            SessionResponses responses) {
        this.auth = auth;
        this.otp = otp;
        this.tokens = tokens;
        this.accounts = accounts;
        this.responses = responses;
    }

    @PostMapping("/send-otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    AuthDtos.CodeSent sendOtp(@Valid @RequestBody AuthDtos.SendOtp request) {
        auth.sendSignInCode(request.channel(), request.destination());
        return new AuthDtos.CodeSent(otp.resendAfter().toSeconds(), otp.validFor().toSeconds());
    }

    @PostMapping("/verify-otp")
    ResponseEntity<AuthDtos.Session> verifyOtp(@Valid @RequestBody AuthDtos.VerifyOtp request) {
        return responses.of(auth.verifySignInCode(request.channel(), request.destination(), request.code()));
    }

    @PostMapping("/register")
    ResponseEntity<AuthDtos.Session> register(@Valid @RequestBody AuthDtos.Register request) {
        return responses.of(
                auth.register(request.registrationToken(), request.name(), request.phone(), request.email()));
    }

    @PostMapping("/login")
    ResponseEntity<AuthDtos.Session> login(@Valid @RequestBody AuthDtos.Login request) {
        return responses.of(auth.login(request.email(), request.password()));
    }

    /** JSON is required so another website cannot trigger this with a plain form post. */
    @PostMapping(value = "/refresh", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AuthDtos.Session> refresh(@Valid @RequestBody AuthDtos.Refresh request,
            @CookieValue(name = SessionResponses.COOKIE, required = false) String cookie) {
        boolean fromCookie = request.refreshToken() == null;
        Tokens issued = tokens.refresh(require(fromCookie ? cookie : request.refreshToken()));
        return responses.tokens(issued, null, fromCookie);
    }

    @PostMapping(value = "/logout", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> logout(@Valid @RequestBody AuthDtos.Refresh request,
            @CookieValue(name = SessionResponses.COOKIE, required = false) String cookie) {
        String token = request.refreshToken() != null ? request.refreshToken() : cookie;
        if (token != null) {
            tokens.logout(token);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, responses.cookie("", Duration.ZERO))
                .build();
    }

    @GetMapping("/me")
    UserAccount me(@AuthenticationPrincipal UUID userId) {
        return accounts.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in"));
    }

    private static String require(String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Please sign in again");
        }
        return token;
    }
}
