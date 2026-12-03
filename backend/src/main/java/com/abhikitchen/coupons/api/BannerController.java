package com.abhikitchen.coupons.api;

import com.abhikitchen.coupons.service.BannerService;
import com.abhikitchen.coupons.service.BannerViews;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1")
class BannerController {

    private final BannerService banners;

    BannerController(BannerService banners) {
        this.banners = banners;
    }

    @GetMapping("/banners")
    List<BannerViews.Banner> showing() {
        return banners.showing();
    }

    @GetMapping("/admin/banners")
    List<BannerViews.Banner> all() {
        return banners.all();
    }

    @PostMapping("/admin/banners")
    @ResponseStatus(HttpStatus.CREATED)
    BannerViews.Banner create(@AuthenticationPrincipal UUID adminId, @Valid @RequestBody BannerViews.Input input) {
        return banners.create(adminId, input);
    }

    @PutMapping("/admin/banners/{id}")
    BannerViews.Banner update(@AuthenticationPrincipal UUID adminId, @PathVariable UUID id,
            @Valid @RequestBody BannerViews.Input input) {
        return banners.update(adminId, id, input);
    }

    @DeleteMapping("/admin/banners/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal UUID adminId, @PathVariable UUID id) {
        banners.delete(adminId, id);
    }
}
