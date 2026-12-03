package com.abhikitchen.integrations;

import com.abhikitchen.users.ContactChannel;
import java.time.Duration;

public interface OtpSender {

    ContactChannel channel();

    /** False when the sender is not configured. */
    boolean isAvailable();

    void send(String destination, String code, Duration validFor);
}
