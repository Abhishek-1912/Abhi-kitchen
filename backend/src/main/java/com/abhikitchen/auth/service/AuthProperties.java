package com.abhikitchen.auth.service;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.auth")
public record AuthProperties(String jwtSecret, String otpHashKey, Duration accessTokenTtl, Duration refreshTokenTtl,
        Duration registrationTokenTtl, Duration otpTtl, int otpLength, int otpMaxAttempts, Duration otpResendAfter,
        Duration otpWindow, int otpMaxPerWindow) {
}
