package com.abhikitchen.coupons.api;

import com.abhikitchen.cart.service.CartService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.coupons.service.AppliedCoupon;
import com.abhikitchen.coupons.service.CouponService;
import com.abhikitchen.coupons.service.CouponViews;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class CouponController {

    record Check(@NotBlank @Size(max = 40) String code) {
    }

    record Checked(String code, String discount, String subtotal) {
    }

    record Status(@NotNull Boolean active) {
    }

    private final CouponService coupons;
    private final CartService cart;

    CouponController(CouponService coupons, CartService cart) {
        this.coupons = coupons;
        this.cart = cart;
    }

    @GetMapping("/coupons/available")
    List<CouponViews.Offer> available(@AuthenticationPrincipal UUID userId) {
        return coupons.available(userId);
    }

    @PostMapping("/coupons/validate")
    Checked validate(@AuthenticationPrincipal UUID userId, @Valid @RequestBody Check request) {
        String subtotal = cart.view(userId).subtotal();
        BigDecimal amount = new BigDecimal(subtotal);
        if (amount.signum() == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CART_EMPTY", "Add something to your cart first");
        }
        AppliedCoupon applied = coupons.evaluate(userId, request.code(), amount);
        return new Checked(applied.code(), Money.format(applied.discount()), subtotal);
    }

    @GetMapping("/admin/coupons")
    List<CouponViews.Admin> all() {
        return coupons.all();
    }

    @PostMapping("/admin/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    CouponViews.Admin create(@AuthenticationPrincipal UUID admin, @Valid @RequestBody CouponViews.Input input) {
        return coupons.create(admin, input);
    }

    @PutMapping("/admin/coupons/{id}")
    CouponViews.Admin update(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody CouponViews.Input input) {
        return coupons.update(admin, id, input);
    }

    @PatchMapping("/admin/coupons/{id}/status")
    CouponViews.Admin status(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody Status request) {
        return coupons.setActive(admin, id, request.active());
    }
}
