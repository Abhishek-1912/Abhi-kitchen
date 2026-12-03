package com.abhikitchen.auth.service;

import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.users.service.UserAccounts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin from settings when there is none. */
@Component
class FirstAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdmin.class);

    private final UserAccounts accounts;
    private final String name;
    private final String phone;
    private final String email;
    private final String password;

    FirstAdmin(UserAccounts accounts, @Value("${app.admin.name:}") String name,
            @Value("${app.admin.phone:}") String phone, @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String password) {
        this.accounts = accounts;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            return;
        }
        if (name.isBlank() || password.length() < 12 || password.getBytes().length > 72) {
            throw new IllegalStateException("Set ADMIN_NAME, ADMIN_PHONE and an ADMIN_PASSWORD of 12 to 72 characters");
        }
        if (accounts.createFirstAdmin(name, Contacts.mobile(phone), Contacts.email(email), password)) {
            log.info("Created the first admin account");
        }
    }
}
