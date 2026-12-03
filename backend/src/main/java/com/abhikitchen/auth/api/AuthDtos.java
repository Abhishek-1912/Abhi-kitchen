package com.abhikitchen.auth.api;

import com.abhikitchen.users.ContactChannel;
import com.abhikitchen.users.service.UserAccount;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

final class AuthDtos {

    private AuthDtos() {
    }

    record SendOtp(@NotNull ContactChannel channel, @NotBlank @Size(max = 254) String destination) {
    }

    record VerifyOtp(@NotNull ContactChannel channel, @NotBlank @Size(max = 254) String destination,
            @NotNull @Pattern(regexp = "\\d{4,8}", message = "Enter the code") String code) {
    }

    record Register(@NotBlank @Size(max = 4096) String registrationToken, @NotBlank @Size(max = 120) String name,
            @Size(max = 20) String phone, @Size(max = 254) String email) {
    }

    record Login(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {
    }

    record Refresh(@Size(max = 200) String refreshToken) {
    }

    record CodeSent(long resendAfterSeconds, long expiresInSeconds) {
    }

    /** The refresh token is left out for admin and staff, who receive it as an HttpOnly cookie. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Session(Boolean registered, String accessToken, Long expiresInSeconds, String refreshToken,
            String registrationToken, UserAccount user) {
    }
}
