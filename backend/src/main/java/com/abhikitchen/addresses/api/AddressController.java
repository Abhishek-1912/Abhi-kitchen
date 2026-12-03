package com.abhikitchen.addresses.api;

import com.abhikitchen.addresses.service.AddressInput;
import com.abhikitchen.addresses.service.AddressService;
import com.abhikitchen.addresses.service.AddressView;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers/addresses")
class AddressController {

    record Point(@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {
    }

    record Serviceability(boolean deliverable) {
    }

    private final AddressService addresses;
    private final KitchenSettingsService kitchen;

    AddressController(AddressService addresses, KitchenSettingsService kitchen) {
        this.addresses = addresses;
        this.kitchen = kitchen;
    }

    @GetMapping
    List<AddressView> list(@AuthenticationPrincipal UUID userId) {
        return addresses.list(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AddressView add(@AuthenticationPrincipal UUID userId, @Valid @RequestBody AddressInput input) {
        return addresses.add(userId, input);
    }

    @PutMapping("/{id}")
    AddressView update(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
            @Valid @RequestBody AddressInput input) {
        return addresses.update(userId, id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        addresses.delete(userId, id);
    }

    @PutMapping("/{id}/default")
    AddressView makeDefault(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return addresses.makeDefault(userId, id);
    }

    @PostMapping("/check")
    Serviceability check(@Valid @RequestBody Point point) {
        return new Serviceability(kitchen.delivers(point.latitude(), point.longitude()));
    }
}
