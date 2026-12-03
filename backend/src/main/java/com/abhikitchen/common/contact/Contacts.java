package com.abhikitchen.common.contact;

import com.abhikitchen.common.error.ApiException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/** One canonical form for Indian mobile numbers and email addresses. */
public final class Contacts {

    private static final Pattern MOBILE = Pattern.compile("(?:\\+?91)?([6-9]\\d{9})");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s,;<>\"]+@[^@\\s,;<>\"]+\\.[^@\\s,;<>\"]{2,}");

    private Contacts() {
    }

    public static String mobile(String input) {
        var match = MOBILE.matcher(input == null ? "" : input.replaceAll("[\\s-]", ""));
        if (!match.matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", "Enter a valid Indian mobile number");
        }
        return "+91" + match.group(1);
    }

    public static String email(String input) {
        String value = input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !EMAIL.matcher(value).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EMAIL", "Enter a valid email address");
        }
        return value;
    }
}
