package com.abhikitchen.auth.api;

import com.abhikitchen.auth.service.AuthService;
import com.abhikitchen.auth.service.OtpService;
import com.abhikitchen.users.service.UserAccount;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Adding or confirming a mobile number or email on a signed-in customer's profile. */
@RestController
@RequestMapping("/api/v1/customers/profile/contact")
class ContactController {

    private final AuthService auth;
    private final OtpService otp;

    ContactController(AuthService auth, OtpService otp) {
        this.auth = auth;
        this.otp = otp;
    }

    @PostMapping("/send-otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    AuthDtos.CodeSent send(@AuthenticationPrincipal UUID userId, @Valid @RequestBody AuthDtos.SendOtp request) {
        auth.sendContactCode(userId, request.channel(), request.destination());
        return new AuthDtos.CodeSent(otp.resendAfter().toSeconds(), otp.validFor().toSeconds());
    }

    @PostMapping("/verify-otp")
    UserAccount verify(@AuthenticationPrincipal UUID userId, @Valid @RequestBody AuthDtos.VerifyOtp request) {
        return auth.verifyContactCode(userId, request.channel(), request.destination(), request.code());
    }
}
