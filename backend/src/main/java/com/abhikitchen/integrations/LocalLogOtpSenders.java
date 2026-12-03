package com.abhikitchen.integrations;

import com.abhikitchen.users.ContactChannel;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * Developer-machine fallback that writes codes to the log. Active only with OTP_LOG_CODES=true,
 * which must never be set on a shared environment.
 */
@Configuration
class LocalLogOtpSenders {

    private static final Logger log = LoggerFactory.getLogger(LocalLogOtpSenders.class);

    @Bean
    @Order(100)
    OtpSender mobileLogSender(@Value("${app.otp.log-codes}") boolean enabled) {
        return sender(ContactChannel.MOBILE, enabled);
    }

    @Bean
    @Order(100)
    OtpSender emailLogSender(@Value("${app.otp.log-codes}") boolean enabled) {
        return sender(ContactChannel.EMAIL, enabled);
    }

    private static OtpSender sender(ContactChannel channel, boolean enabled) {
        return new OtpSender() {
            @Override
            public ContactChannel channel() {
                return channel;
            }

            @Override
            public boolean isAvailable() {
                return enabled;
            }

            @Override
            public void send(String destination, String code, Duration validFor) {
                log.warn("LOCAL ONLY: code for {} is {}", destination, code);
            }
        };
    }
}
