package com.abhikitchen.addresses.service;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AddressInput(
        @Size(max = 40) String label,
        @NotBlank @Size(max = 60) String houseNo,
        @NotBlank @Size(max = 200) String street,
        @Size(max = 200) String landmark,
        @NotBlank @Size(max = 80) String city,
        @NotBlank @Size(max = 80) String state,
        @NotNull @Pattern(regexp = "[1-9]\\d{5}", message = "Enter a 6-digit PIN code") String pincode,
        @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        Boolean makeDefault) {

    boolean wantsDefault() {
        return Boolean.TRUE.equals(makeDefault);
    }
}
