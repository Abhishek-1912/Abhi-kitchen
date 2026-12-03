package com.abhikitchen.orders.settings.api;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import com.abhikitchen.orders.settings.service.PublicSettings;
import com.abhikitchen.orders.settings.service.SettingsValues;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class SettingsController {

    private final KitchenSettingsService settings;

    SettingsController(KitchenSettingsService settings) {
        this.settings = settings;
    }

    @GetMapping("/settings/public")
    PublicSettings publicSettings() {
        return settings.publicView();
    }

    @GetMapping("/admin/settings")
    SettingsValues current() {
        return settings.current().orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                "SETTINGS_NOT_CONFIGURED", "Kitchen settings have not been saved yet"));
    }

    @PutMapping("/admin/settings")
    SettingsValues save(@AuthenticationPrincipal UUID adminId, @Valid @RequestBody SettingsValues values) {
        return settings.save(adminId, values);
    }
}
