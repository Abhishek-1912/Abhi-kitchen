package com.abhikitchen.categories.service;

import java.util.UUID;

/** Published before a category is removed; a listener may throw to refuse. */
public record CategoryDeleting(UUID categoryId) {
}
