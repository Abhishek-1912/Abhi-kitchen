package com.abhikitchen.menu.service;

import java.util.Set;
import java.util.UUID;

/** The price authority for dishes and add-ons (PRD 5.4). */
public interface MenuPricing {

    Selection price(UUID foodItemId, Set<UUID> addonIds);
}
