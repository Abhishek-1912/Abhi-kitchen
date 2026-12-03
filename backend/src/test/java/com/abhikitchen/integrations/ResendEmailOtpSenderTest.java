package com.abhikitchen.integrations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ResendEmailOtpSenderTest {

    @Test
    void sendsTheCodeToResend() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var sender = new ResendEmailOtpSender(builder, "test-key", "Abhi Kitchen <codes@example.test>");
        server.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(jsonPath("$.to[0]").value("person@example.test"))
                .andExpect(jsonPath("$.text").value(containsString("123456")))
                .andRespond(withSuccess());

        sender.send("person@example.test", "123456", Duration.ofMinutes(5));

        server.verify();
    }

    @Test
    void isOffWithoutAKey() {
        assertThat(new ResendEmailOtpSender(RestClient.builder(), "", "a@example.test").isAvailable()).isFalse();
    }
}
