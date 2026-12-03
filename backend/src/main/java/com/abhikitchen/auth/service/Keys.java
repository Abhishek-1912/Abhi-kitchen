package com.abhikitchen.auth.service;

import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

final class Keys {

    private Keys() {
    }

    static SecretKey hmac(String base64, String setting) {
        byte[] bytes = Base64.getDecoder().decode(base64.trim());
        if (bytes.length < 32) {
            throw new IllegalStateException(setting + " must be at least 32 random bytes, base64 encoded");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
