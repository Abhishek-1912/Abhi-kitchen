package com.abhikitchen.orders.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeliveryOtpCipherTest {

    private final DeliveryOtpCipher cipher = new DeliveryOtpCipher(Base64.getEncoder().encodeToString(new byte[32]));
    private final UUID order = UUID.randomUUID();

    @Test
    void customerCanReadTheOtpBack() {
        String stored = cipher.encrypt("4829", order);
        assertThat(stored).doesNotContain("4829");
        assertThat(cipher.decrypt(stored, order)).isEqualTo("4829");
    }

    @Test
    void sameOtpIsStoredDifferentlyEachTime() {
        assertThat(cipher.encrypt("4829", order)).isNotEqualTo(cipher.encrypt("4829", order));
    }

    @Test
    void valueCopiedToAnotherOrderDoesNotDecrypt() {
        String stored = cipher.encrypt("4829", order);
        assertThatThrownBy(() -> cipher.decrypt(stored, UUID.randomUUID())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shortKeyIsRejected() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);
        assertThatThrownBy(() -> new DeliveryOtpCipher(shortKey)).isInstanceOf(IllegalStateException.class);
    }
}
