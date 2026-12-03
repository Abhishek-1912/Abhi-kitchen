package com.abhikitchen.auth.service;

import com.abhikitchen.auth.domain.OtpVerification;
import com.abhikitchen.auth.repository.OtpVerificationRepository;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.integrations.OtpSender;
import com.abhikitchen.users.ContactChannel;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OtpService {

    public static final String SIGN_IN = "SIGN_IN";

    private static final Logger log = LoggerFactory.getLogger(OtpService.class);

    private final OtpVerificationRepository codes;
    private final List<OtpSender> senders;
    private final AuthProperties settings;
    private final TransactionTemplate transaction;
    private final SecretKey hashKey;
    private final SecureRandom random = new SecureRandom();

    OtpService(OtpVerificationRepository codes, List<OtpSender> senders, AuthProperties settings,
            TransactionTemplate transaction) {
        this.codes = codes;
        this.senders = senders;
        this.settings = settings;
        this.transaction = transaction;
        this.hashKey = Keys.hmac(settings.otpHashKey(), "OTP_HASH_KEY");
    }

    public static String normalise(ContactChannel channel, String destination) {
        return channel == ContactChannel.MOBILE ? Contacts.mobile(destination) : Contacts.email(destination);
    }

    /** @param destination already normalised */
    public void send(ContactChannel channel, String destination, String purpose) {
        OtpSender sender = senders.stream()
                .filter(s -> s.channel() == channel && s.isAvailable())
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "CHANNEL_UNAVAILABLE",
                        channel == ContactChannel.MOBILE ? "Mobile codes are not available yet. Try email."
                                : "Email codes are not available yet. Try your mobile number."));
        String code = newCode();
        transaction.executeWithoutResult(tx -> {
            codes.lockDestination(destination);
            Instant now = Instant.now();
            boolean tooSoon = codes.findFirstByDestinationOrderByCreatedAtDesc(destination)
                    .map(last -> last.getCreatedAt().plus(settings.otpResendAfter()).isAfter(now))
                    .orElse(false);
            if (tooSoon || codes.countByDestinationAndCreatedAtAfter(destination, now.minus(settings.otpWindow()))
                    >= settings.otpMaxPerWindow()) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_RATE_LIMITED",
                        "Please wait before asking for another code");
            }
            OtpVerification entry = new OtpVerification();
            entry.setChannel(channel);
            entry.setDestination(destination);
            entry.setPurpose(purpose);
            entry.setOtpHash(hash(code, destination, purpose));
            entry.setExpiresAt(now.plus(settings.otpTtl()));
            codes.save(entry);
        });
        try {
            sender.send(destination, code, settings.otpTtl());
        } catch (RuntimeException e) {
            log.error("Sending a {} code failed: {}", channel, e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "OTP_SEND_FAILED",
                    "We could not send the code. Please try again shortly.");
        }
    }

    /** Throws unless this is the newest unused, unexpired code. A correct code works once. */
    public void verify(String destination, String purpose, String code) {
        OtpVerification entry = codes.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(destination, purpose)
                .filter(o -> o.getVerifiedAt() == null)
                .orElseThrow(OtpService::invalid);
        if (entry.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP_EXPIRED", "That code has expired. Ask for a new one.");
        }
        if (codes.countAttempt(entry.getId(), settings.otpMaxAttempts()) == 0) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_ATTEMPTS_EXCEEDED",
                    "Too many attempts. Ask for a new code.");
        }
        boolean matches = MessageDigest.isEqual(
                hash(code, destination, purpose).getBytes(StandardCharsets.US_ASCII),
                entry.getOtpHash().getBytes(StandardCharsets.US_ASCII));
        if (!matches || codes.consume(entry.getId(), Instant.now()) == 0) {
            throw invalid();
        }
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "Asia/Kolkata")
    void removeExpiredCodes() {
        codes.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(1)));
    }

    public Duration resendAfter() {
        return settings.otpResendAfter();
    }

    public Duration validFor() {
        return settings.otpTtl();
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "OTP_INVALID", "That code is not correct");
    }

    private String newCode() {
        int bound = (int) Math.pow(10, settings.otpLength());
        return String.format("%0" + settings.otpLength() + "d", random.nextInt(bound));
    }

    private String hash(String code, String destination, String purpose) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hashKey);
            return HexFormat.of().formatHex(
                    mac.doFinal((purpose + "|" + destination + "|" + code).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Old codes serve no purpose once past the rate-limit window. */
    @Scheduled(cron = "0 30 3 * * *", zone = "Asia/Kolkata")
    void removeOldCodes() {
        codes.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(1)));
    }
}
