package com.abhikitchen.orders.settings.service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface KitchenSettingsService {

    Optional<SettingsValues> current();

    SettingsValues save(UUID adminId, SettingsValues values);

    PublicSettings publicView();

    /** Whether a point is inside the delivery radius. Fails if the kitchen has not been configured. */
    boolean delivers(BigDecimal latitude, BigDecimal longitude);
}
