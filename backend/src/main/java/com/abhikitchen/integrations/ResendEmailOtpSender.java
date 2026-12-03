package com.abhikitchen.integrations;

import com.abhikitchen.users.ContactChannel;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Email codes through Resend (https://resend.com). */
@Component
@Order(10)
public class ResendEmailOtpSender implements OtpSender {

    private final RestClient client;
    private final String apiKey;
    private final String from;

    @Autowired
    ResendEmailOtpSender(@Value("${app.email.resend-api-key:}") String apiKey,
            @Value("${app.email.from:}") String from) {
        this(RestClient.builder().requestFactory(timedRequests()), apiKey, from);
    }

    ResendEmailOtpSender(RestClient.Builder builder, String apiKey, String from) {
        this.client = builder.baseUrl("https://api.resend.com").build();
        this.apiKey = apiKey;
        this.from = from;
    }

    private static JdkClientHttpRequestFactory timedRequests() {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        return factory;
    }

    @Override
    public ContactChannel channel() {
        return ContactChannel.EMAIL;
    }

    @Override
    public boolean isAvailable() {
        return !apiKey.isBlank() && !from.isBlank();
    }

    @Override
    public void send(String destination, String code, Duration validFor) {
        client.post()
                .uri("/emails")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "from", from,
                        "to", List.of(destination),
                        "subject", "Your Abhi Kitchen code",
                        "text", "Your Abhi Kitchen code is " + code + ". It is valid for " + validFor.toMinutes()
                                + " minutes. Do not share it with anyone."))
                .retrieve()
                .toBodilessEntity();
    }
}
