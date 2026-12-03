package com.abhikitchen.cart.api;

import com.abhikitchen.cart.service.CartService;
import com.abhikitchen.cart.service.CartView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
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

/** Requests carry dishes and quantities only. Any price a client sends is ignored. */
@RestController
@RequestMapping("/api/v1/cart")
class CartController {

    record Add(@NotNull UUID foodItemId, @Min(1) @Max(CartService.MAX_QUANTITY) int quantity,
            @NotNull @Size(max = 50) Set<@NotNull UUID> addonIds) {
    }

    record Change(@Min(1) @Max(CartService.MAX_QUANTITY) int quantity,
            @NotNull @Size(max = 50) Set<@NotNull UUID> addonIds) {
    }

    private final CartService cart;

    CartController(CartService cart) {
        this.cart = cart;
    }

    @GetMapping
    CartView view(@AuthenticationPrincipal UUID userId) {
        return cart.view(userId);
    }

    @PostMapping("/items")
    CartView add(@AuthenticationPrincipal UUID userId, @Valid @RequestBody Add request) {
        return cart.add(userId, request.foodItemId(), request.quantity(), request.addonIds());
    }

    @PutMapping("/items/{id}")
    CartView change(@AuthenticationPrincipal UUID userId, @PathVariable UUID id, @Valid @RequestBody Change request) {
        return cart.change(userId, id, request.quantity(), request.addonIds());
    }

    @DeleteMapping("/items/{id}")
    CartView remove(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return cart.remove(userId, id);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void clear(@AuthenticationPrincipal UUID userId) {
        cart.clear(userId);
    }
}
