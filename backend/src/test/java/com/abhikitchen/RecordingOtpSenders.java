package com.abhikitchen;

import com.abhikitchen.integrations.OtpSender;
import com.abhikitchen.users.ContactChannel;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/** Captures codes instead of sending them. */
@TestConfiguration
public class RecordingOtpSenders {

    public static final Map<String, String> SENT = new ConcurrentHashMap<>();

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    OtpSender recordingMobileSender() {
        return recording(ContactChannel.MOBILE);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    OtpSender recordingEmailSender() {
        return recording(ContactChannel.EMAIL);
    }

    private static OtpSender recording(ContactChannel channel) {
        return new OtpSender() {
            @Override
            public ContactChannel channel() {
                return channel;
            }

            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public void send(String destination, String code, Duration validFor) {
                SENT.put(destination, code);
            }
        };
    }
}
