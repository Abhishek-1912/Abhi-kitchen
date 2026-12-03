package com.abhikitchen.auth.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.users.ContactChannel;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    /** Exactly one of {@code tokens} and {@code registrationToken} is set. */
    public record SignIn(Tokens tokens, UserAccount account, String registrationToken) {
    }

    private final OtpService otp;
    private final TokenService tokens;
    private final UserAccounts accounts;
    private final AuditService audit;

    AuthService(OtpService otp, TokenService tokens, UserAccounts accounts, AuditService audit) {
        this.otp = otp;
        this.tokens = tokens;
        this.accounts = accounts;
        this.audit = audit;
    }

    public void sendSignInCode(ContactChannel channel, String destination) {
        otp.send(channel, OtpService.normalise(channel, destination), OtpService.SIGN_IN);
    }

    public SignIn verifySignInCode(ContactChannel channel, String destination, String code) {
        String normalised = OtpService.normalise(channel, destination);
        otp.verify(normalised, OtpService.SIGN_IN, code);
        Optional<UserAccount> existing = accounts.findForOtpSignIn(channel, normalised);
        if (existing.isEmpty()) {
            return new SignIn(null, null, tokens.registrationToken(new RegistrationClaim(channel, normalised)));
        }
        UserAccount account = requireActive(accounts.markVerified(existing.get().id(), channel));
        return signedIn(account, "SIGN_IN");
    }

    public SignIn register(String registrationToken, String name, String phone, String email) {
        RegistrationClaim claim = tokens.readRegistrationToken(registrationToken);
        boolean byMobile = claim.channel() == ContactChannel.MOBILE;
        String mobile = byMobile ? claim.destination() : Contacts.mobile(phone);
        String mail = !byMobile ? claim.destination()
                : email == null || email.isBlank() ? null : Contacts.email(email);
        return signedIn(accounts.createCustomer(name.trim(), mobile, mail, claim.channel()), "REGISTER");
    }

    public SignIn login(String email, String password) {
        UserAccount account = accounts.authenticateStaff(Contacts.email(email), password)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Email or password is not correct"));
        return signedIn(account, "STAFF_LOGIN");
    }

    public void sendContactCode(UUID userId, ContactChannel channel, String destination) {
        otp.send(channel, OtpService.normalise(channel, destination), contactPurpose(userId));
    }

    public UserAccount verifyContactCode(UUID userId, ContactChannel channel, String destination, String code) {
        String normalised = OtpService.normalise(channel, destination);
        otp.verify(normalised, contactPurpose(userId), code);
        UserAccount account = accounts.setVerifiedContact(userId, channel, normalised);
        audit.record(userId, "VERIFY_" + channel, "User", userId);
        return account;
    }

    private static String contactPurpose(UUID userId) {
        return "CONTACT:" + userId;
    }

    private SignIn signedIn(UserAccount account, String action) {
        Tokens issued = tokens.issue(account);
        audit.record(account.id(), action, "User", account.id());
        return new SignIn(issued, account, null);
    }

    private static UserAccount requireActive(UserAccount account) {
        if (!account.active()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account is not active");
        }
        return account;
    }
}
