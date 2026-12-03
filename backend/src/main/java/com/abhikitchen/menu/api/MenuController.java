package com.abhikitchen.menu.api;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.menu.service.MenuService;
import com.abhikitchen.menu.service.MenuViews;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/food-items")
class MenuController {

    private final MenuService menu;

    MenuController(MenuService menu) {
        this.menu = menu;
    }

    @GetMapping
    PageResponse<MenuViews.Item> list(@RequestParam(required = false) UUID category,
            @RequestParam(required = false) Boolean veg, @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) Boolean popular,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (Boolean.TRUE.equals(popular)) {
            return menu.popular(category, veg, featured, page, size);
        }
        return menu.browse(category, veg, featured, null, page, size);
    }

    @GetMapping("/search")
    PageResponse<MenuViews.Item> search(@RequestParam String q, @RequestParam(required = false) Boolean veg,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (q.isBlank() || q.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", "Type 1 to 100 characters to search");
        }
        return menu.browse(null, veg, null, q, page, size);
    }

    @GetMapping("/{id}")
    MenuViews.ItemDetail detail(@PathVariable UUID id) {
        return menu.detail(id);
    }
}
