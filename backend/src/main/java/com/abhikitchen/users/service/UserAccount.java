package com.abhikitchen.users.service;

import com.abhikitchen.users.Role;
import java.util.UUID;

public record UserAccount(UUID id, String name, String phone, boolean phoneVerified, String email,
        boolean emailVerified, Role role, boolean active, boolean canAcceptRejectOrders) {
}
