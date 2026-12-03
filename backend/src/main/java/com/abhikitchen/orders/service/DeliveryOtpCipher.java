package com.abhikitchen.orders.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Encrypts the delivery OTP (AES-256-GCM). It is encrypted rather than hashed because the customer app
 * has to show it (PRD 6.5). The order id is bound to the ciphertext, so a value copied to another order
 * does not decrypt. Only the customer who owns the order may ever be sent the plain value.
 */
@Component
public class DeliveryOtpCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public DeliveryOtpCipher(@Value("${app.delivery-otp.key}") String base64Key) {
        byte[] bytes = Base64.getDecoder().decode(base64Key.trim());
        if (bytes.length != KEY_BYTES) {
            throw new IllegalStateException("DELIVERY_OTP_KEY must be 32 random bytes, base64 encoded");
        }
        this.key = new SecretKeySpec(bytes, "AES");
    }

    public String encrypt(String otp, UUID orderId) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        byte[] encrypted = run(Cipher.ENCRYPT_MODE, iv, otp.getBytes(StandardCharsets.UTF_8), orderId);
        return Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array());
    }

    public String decrypt(String stored, UUID orderId) {
        ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(stored));
        byte[] iv = new byte[IV_BYTES];
        buffer.get(iv);
        byte[] encrypted = new byte[buffer.remaining()];
        buffer.get(encrypted);
        return new String(run(Cipher.DECRYPT_MODE, iv, encrypted, orderId), StandardCharsets.UTF_8);
    }

    private byte[] run(int mode, byte[] iv, byte[] input, UUID orderId) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(orderId.toString().getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Delivery OTP could not be processed", e);
        }
    }
}
