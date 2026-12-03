package com.abhikitchen.auth.api;

import com.abhikitchen.auth.service.AuthService.SignIn;
import com.abhikitchen.auth.service.Tokens;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.service.UserAccount;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/** Mobile clients receive the refresh token in the body; the admin web app only as an HttpOnly cookie. */
@Component
class SessionResponses {

    static final String COOKIE = "ak_refresh";

    private final boolean secureCookie;

    SessionResponses(@Value("${app.auth.secure-cookie}") boolean secureCookie) {
        this.secureCookie = secureCookie;
    }

    ResponseEntity<AuthDtos.Session> of(SignIn result) {
        if (result.tokens() == null) {
            return ResponseEntity.ok(
                    new AuthDtos.Session(false, null, null, null, result.registrationToken(), null));
        }
        Role role = result.account().role();
        return tokens(result.tokens(), result.account(), role == Role.ADMIN || role == Role.KITCHEN_STAFF);
    }

    ResponseEntity<AuthDtos.Session> tokens(Tokens tokens, UserAccount user, boolean asCookie) {
        var body = new AuthDtos.Session(true, tokens.accessToken(), tokens.accessTokenTtl().toSeconds(),
                asCookie ? null : tokens.refreshToken(), null, user);
        var response = ResponseEntity.ok();
        if (asCookie) {
            response.header(HttpHeaders.SET_COOKIE, cookie(tokens.refreshToken(), tokens.refreshTokenTtl()));
        }
        return response.body(body);
    }

    String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(secureCookie).sameSite("Strict")
                .path("/api/v1/auth").maxAge(maxAge).build().toString();
    }
}
