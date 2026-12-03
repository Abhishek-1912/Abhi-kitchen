package com.abhikitchen.addresses.service;

import java.math.BigDecimal;
import java.util.UUID;

public record AddressView(UUID id, String label, String houseNo, String street, String landmark, String address,
        String city, String state, String pincode, BigDecimal latitude, BigDecimal longitude, boolean isDefault,
        boolean deliverable) {
}
