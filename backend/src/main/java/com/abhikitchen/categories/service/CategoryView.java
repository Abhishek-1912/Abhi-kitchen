package com.abhikitchen.categories.service;

import java.util.UUID;

public record CategoryView(UUID id, String name, String imageUrl, boolean active, int sortOrder) {
}
