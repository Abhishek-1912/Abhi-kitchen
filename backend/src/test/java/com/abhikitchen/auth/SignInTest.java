package com.abhikitchen.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.abhikitchen.PostgresTest;
import com.abhikitchen.RecordingOtpSenders;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class SignInTest extends PostgresTest {

    record Reply(int status, String body, String setCookie) {
        <T> T read(String path) {
            return JsonPath.read(body, path);
        }

        String code() {
            return read("$.code");
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    // ----- sign-up and sign-in -----

    @Test
    void customerSignsUpByMobileThenSignsIn() throws Exception {
        String phone = phone();
        Reply first = signIn("MOBILE", phone);
        assertThat(first.<Boolean>read("$.registered")).isFalse();

        Reply session = register(first, "Asha", null, null);
        assertThat(session.status()).isEqualTo(200);
        assertThat(session.<String>read("$.user.phone")).isEqualTo("+91" + phone);
        assertThat(session.<Boolean>read("$.user.phoneVerified")).isTrue();

        age("+91" + phone);
        Reply again = signIn("MOBILE", "+91 " + phone);
        assertThat(again.<Boolean>read("$.registered")).isTrue();
        assertThat(again.<String>read("$.user.id")).isEqualTo(session.<String>read("$.user.id"));
    }

    @Test
    void customerSignsUpByEmailAndTheNumberStaysUnverified() throws Exception {
        String email = email();
        Reply session = register(signIn("EMAIL", email.toUpperCase()), "Ravi", phone(), null);
        assertThat(session.<String>read("$.user.email")).isEqualTo(email);
        assertThat(session.<Boolean>read("$.user.emailVerified")).isTrue();
        assertThat(session.<Boolean>read("$.user.phoneVerified")).isFalse();

        age(email);
        assertThat(signIn("EMAIL", email).<Boolean>read("$.registered")).isTrue();
    }

    @Test
    void unverifiedNumberNeverOpensAnotherAccount() throws Exception {
        String phone = phone();
        register(signIn("EMAIL", email()), "Typed a number", phone, null);

        Reply byMobile = signIn("MOBILE", phone);
        assertThat(byMobile.<Boolean>read("$.registered")).isFalse();
        assertThat(register(byMobile, "Real owner", null, null).status()).isEqualTo(200);
    }

    @Test
    void emailSignUpNeedsAPhoneNumber() throws Exception {
        Reply reply = register(signIn("EMAIL", email()), "No phone", null, null);
        assertThat(reply.status()).isEqualTo(400);
        assertThat(reply.code()).isEqualTo("INVALID_PHONE");
    }

    @Test
    void addedContactWorksOnlyAfterVerification() throws Exception {
        String phone = phone();
        Reply session = register(signIn("MOBILE", phone), "Meena", null, null);
        String token = session.read("$.accessToken");
        String email = email();

        assertThat(call(auth(put("/api/v1/customers/profile"), token),
                "{\"name\":\"Meena\",\"phone\":\"" + phone + "\",\"email\":\"" + email + "\"}")
                .<Boolean>read("$.emailVerified")).isFalse();
        age(email);
        assertThat(signIn("EMAIL", email).<Boolean>read("$.registered")).isFalse();

        age(email);
        call(auth(post("/api/v1/customers/profile/contact/send-otp"), token), contact("EMAIL", email));
        Reply verified = call(auth(post("/api/v1/customers/profile/contact/verify-otp"), token),
                verification("EMAIL", email, RecordingOtpSenders.SENT.get(email)));
        assertThat(verified.<Boolean>read("$.emailVerified")).isTrue();
        age(email);
        assertThat(signIn("EMAIL", email).<String>read("$.user.id")).isEqualTo(session.<String>read("$.user.id"));
    }

    @Test
    void changingTheOnlyVerifiedContactIsRefused() throws Exception {
        Reply session = register(signIn("MOBILE", phone()), "Kiran", null, null);
        Reply reply = call(auth(put("/api/v1/customers/profile"), session.read("$.accessToken")),
                "{\"name\":\"Kiran\",\"phone\":\"" + phone() + "\"}");
        assertThat(reply.code()).isEqualTo("NO_VERIFIED_CONTACT");
    }

    // ----- codes -----

    @Test
    void wrongCodeFailsAndRightCodeWorksOnce() throws Exception {
        String email = email();
        send("EMAIL", email);
        String code = RecordingOtpSenders.SENT.get(email);
        assertThat(verify("EMAIL", email, wrong(code)).code()).isEqualTo("OTP_INVALID");
        assertThat(verify("EMAIL", email, code).status()).isEqualTo(200);
        assertThat(verify("EMAIL", email, code).code()).isEqualTo("OTP_INVALID");
    }

    @Test
    void codeIsStoredOnlyAsAHash() throws Exception {
        String email = email();
        send("EMAIL", email);
        String stored = jdbc.queryForObject(
                "SELECT otp_hash FROM otp_verifications WHERE destination = ?", String.class, email);
        assertThat(stored).hasSize(64).isNotEqualTo(RecordingOtpSenders.SENT.get(email));
    }

    @Test
    void expiredCodeFails() throws Exception {
        String email = email();
        send("EMAIL", email);
        jdbc.update("UPDATE otp_verifications SET expires_at = now() - interval '1 second' WHERE destination = ?", email);
        assertThat(verify("EMAIL", email, RecordingOtpSenders.SENT.get(email)).code()).isEqualTo("OTP_EXPIRED");
    }

    @Test
    void fiveWrongAttemptsBlockEvenTheRightCode() throws Exception {
        String email = email();
        send("EMAIL", email);
        String code = RecordingOtpSenders.SENT.get(email);
        for (int i = 0; i < 5; i++) {
            assertThat(verify("EMAIL", email, wrong(code)).code()).isEqualTo("OTP_INVALID");
        }
        assertThat(verify("EMAIL", email, code).code()).isEqualTo("OTP_ATTEMPTS_EXCEEDED");
    }

    @Test
    void codesCannotBeRequestedTooOften() throws Exception {
        String email = email();
        assertThat(send("EMAIL", email).status()).isEqualTo(202);
        assertThat(send("EMAIL", email).code()).isEqualTo("OTP_RATE_LIMITED");
        age(email);
        assertThat(send("EMAIL", email).status()).isEqualTo(202);
        age(email);
        assertThat(send("EMAIL", email).status()).isEqualTo(202);
        age(email);
        assertThat(send("EMAIL", email).code()).isEqualTo("OTP_RATE_LIMITED");
    }

    @Test
    void signInCodeCannotBeUsedToAddAContact() throws Exception {
        String token = register(signIn("MOBILE", phone()), "Dev", null, null).read("$.accessToken");
        String email = email();
        send("EMAIL", email);
        Reply reply = call(auth(post("/api/v1/customers/profile/contact/verify-otp"), token),
                verification("EMAIL", email, RecordingOtpSenders.SENT.get(email)));
        assertThat(reply.code()).isEqualTo("OTP_INVALID");
    }

    // ----- sessions -----

    @Test
    void refreshRotatesAndReuseSignsOutEverywhere() throws Exception {
        Reply session = register(signIn("MOBILE", phone()), "Sana", null, null);
        String original = session.read("$.refreshToken");
        Reply rotated = refresh(original);
        String next = rotated.read("$.refreshToken");
        assertThat(next).isNotEqualTo(original);

        assertThat(refresh(original).code()).isEqualTo("SESSION_EXPIRED");
        assertThat(refresh(next).code()).isEqualTo("SESSION_EXPIRED");
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        String token = register(signIn("MOBILE", phone()), "Om", null, null).read("$.refreshToken");
        assertThat(call(post("/api/v1/auth/logout"), "{\"refreshToken\":\"" + token + "\"}").status()).isEqualTo(204);
        assertThat(refresh(token).code()).isEqualTo("SESSION_EXPIRED");
    }

    @Test
    void registrationTokenIsNotAnAccessToken() throws Exception {
        String registration = signIn("EMAIL", email()).read("$.registrationToken");
        assertThat(call(auth(get("/api/v1/auth/me"), registration), null).status()).isEqualTo(401);
    }

    @Test
    void deletedAccountLosesAccessAtOnce() throws Exception {
        String phone = phone();
        Reply session = register(signIn("MOBILE", phone), "Leaving", null, null);
        String token = session.read("$.accessToken");
        assertThat(call(auth(delete("/api/v1/customers/profile"), token), null).status()).isEqualTo(204);
        assertThat(call(auth(get("/api/v1/auth/me"), token), null).status()).isEqualTo(401);
        assertThat(refresh(session.read("$.refreshToken")).status()).isEqualTo(401);
        assertThat(jdbc.queryForObject("SELECT name FROM users WHERE id = ?::uuid", String.class,
                session.<String>read("$.user.id"))).isEqualTo("Deleted user");
    }

    // ----- admin, partners and roles -----

    @Test
    void adminSignsInWithPasswordAndGetsOnlyACookie() throws Exception {
        Reply login = login("test-only-password");
        assertThat(login.status()).isEqualTo(200);
        assertThat(login.body()).doesNotContain("refreshToken");
        assertThat(login.setCookie()).contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth");

        String value = login.setCookie().substring("ak_refresh=".length(), login.setCookie().indexOf(';'));
        Reply refreshed = call(post("/api/v1/auth/refresh").cookie(new Cookie("ak_refresh", value)), "{}");
        assertThat(refreshed.status()).isEqualTo(200);
        assertThat(refreshed.body()).doesNotContain("refreshToken");
    }

    @Test
    void wrongPasswordFails() throws Exception {
        assertThat(login("not-the-password").code()).isEqualTo("BAD_CREDENTIALS");
    }

    @Test
    void adminCannotSignInWithAnOtp() throws Exception {
        assertThat(signIn("EMAIL", "admin@example.test").<Boolean>read("$.registered")).isFalse();
    }

    @Test
    void partnerSignsInByMobileAndIsKeptToDeliveryPaths() throws Exception {
        String phone = phone();
        jdbc.update("INSERT INTO users (name, phone, role) VALUES ('Partner', ?, 'DELIVERY_PARTNER')", "+91" + phone);
        Reply session = signIn("MOBILE", phone);
        assertThat(session.<String>read("$.user.role")).isEqualTo("DELIVERY_PARTNER");
        String token = session.read("$.accessToken");
        assertThat(status(token, "/api/v1/delivery/profile")).isEqualTo(404); // allowed, but has no partner record
        assertThat(status(token, "/api/v1/customers/profile")).isEqualTo(403);
        assertThat(status(token, "/api/v1/admin/orders")).isEqualTo(403);
    }

    @Test
    void rolesAreRefusedWhereTheyShouldBe() throws Exception {
        String customer = register(signIn("MOBILE", phone()), "Tara", null, null).read("$.accessToken");
        assertThat(status(customer, "/api/v1/customers/profile")).isEqualTo(200);
        assertThat(status(customer, "/api/v1/admin/orders")).isEqualTo(403);
        assertThat(status(customer, "/api/v1/delivery/profile")).isEqualTo(403);

        String admin = login("test-only-password").read("$.accessToken");
        assertThat(status(admin, "/api/v1/admin/orders")).isEqualTo(200);
        assertThat(status(admin, "/api/v1/customers/profile")).isEqualTo(403);

        String email = email();
        jdbc.update("INSERT INTO users (name, phone, email, password_hash, role) "
                + "SELECT 'Cook', '+919000000002', ?, password_hash, 'KITCHEN_STAFF' FROM users WHERE role = 'ADMIN'", email);
        String cook = call(post("/api/v1/auth/login"),
                "{\"email\":\"" + email + "\",\"password\":\"test-only-password\"}").read("$.accessToken");
        assertThat(status(cook, "/api/v1/admin/orders")).isEqualTo(200);
        assertThat(status(cook, "/api/v1/admin/customers")).isEqualTo(403);
    }

    @Test
    void badInputGetsTheStandardErrorShape() throws Exception {
        Reply reply = call(post("/api/v1/auth/send-otp"), "{\"channel\":\"MOBILE\",\"destination\":\"\"}");
        assertThat(reply.status()).isEqualTo(400);
        assertThat(reply.code()).isEqualTo("VALIDATION_FAILED");
        assertThat(reply.<String>read("$.fieldErrors.destination")).isNotBlank();
    }

    // ----- helpers -----

    private static String phone() {
        return "9" + ThreadLocalRandom.current().nextLong(100_000_000L, 999_999_999L);
    }

    private static String email() {
        return "user" + ThreadLocalRandom.current().nextLong(1_000_000_000L) + "@example.test";
    }

    private static String wrong(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    /** Moves earlier codes past the resend wait without leaving the counting window. */
    private void age(String destination) {
        jdbc.update("UPDATE otp_verifications SET created_at = created_at - interval '31 seconds' WHERE destination = ?",
                destination);
    }

    private static String contact(String channel, String destination) {
        return "{\"channel\":\"" + channel + "\",\"destination\":\"" + destination + "\"}";
    }

    private static String verification(String channel, String destination, String code) {
        return "{\"channel\":\"" + channel + "\",\"destination\":\"" + destination + "\",\"code\":\"" + code + "\"}";
    }

    private Reply send(String channel, String destination) throws Exception {
        return call(post("/api/v1/auth/send-otp"), contact(channel, destination));
    }

    private Reply verify(String channel, String destination, String code) throws Exception {
        return call(post("/api/v1/auth/verify-otp"), verification(channel, destination, code));
    }

    private Reply signIn(String channel, String destination) throws Exception {
        assertThat(send(channel, destination).status()).isEqualTo(202);
        String key = channel.equals("EMAIL") ? destination.toLowerCase()
                : "+91" + destination.replace("+91", "").trim();
        return verify(channel, destination, RecordingOtpSenders.SENT.get(key));
    }

    private Reply register(Reply verified, String name, String phone, String email) throws Exception {
        StringBuilder json = new StringBuilder("{\"registrationToken\":\"")
                .append(verified.<String>read("$.registrationToken")).append("\",\"name\":\"").append(name).append('"');
        if (phone != null) {
            json.append(",\"phone\":\"").append(phone).append('"');
        }
        if (email != null) {
            json.append(",\"email\":\"").append(email).append('"');
        }
        return call(post("/api/v1/auth/register"), json.append('}').toString());
    }

    private Reply refresh(String token) throws Exception {
        return call(post("/api/v1/auth/refresh"), "{\"refreshToken\":\"" + token + "\"}");
    }

    private Reply login(String password) throws Exception {
        return call(post("/api/v1/auth/login"),
                "{\"email\":\"admin@example.test\",\"password\":\"" + password + "\"}");
    }

    private int status(String token, String path) throws Exception {
        return call(auth(get(path), token), null).status();
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    private Reply call(MockHttpServletRequestBuilder request, String json) throws Exception {
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        var response = mvc.perform(request).andReturn().getResponse();
        return new Reply(response.getStatus(), response.getContentAsString(), response.getHeader("Set-Cookie"));
    }
}
