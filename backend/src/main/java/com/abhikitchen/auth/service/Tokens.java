package com.abhikitchen.auth.service;

import java.time.Duration;

public record Tokens(String accessToken, String refreshToken, Duration accessTokenTtl, Duration refreshTokenTtl) {
}
