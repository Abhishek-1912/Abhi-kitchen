package com.abhikitchen.users.service;

import java.util.UUID;

/** Published inside the deletion transaction so other modules can remove what they hold. */
public record AccountDeleted(UUID userId) {
}
