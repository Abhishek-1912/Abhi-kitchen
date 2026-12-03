package com.abhikitchen.menu.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.menu.service.MenuInputs;
import com.abhikitchen.menu.service.MenuService;
import com.abhikitchen.menu.service.MenuViews;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminMenuController {

    record Availability(@NotNull Boolean available) {
    }

    private final MenuService menu;

    AdminMenuController(MenuService menu) {
        this.menu = menu;
    }

    @GetMapping("/food-items")
    PageResponse<MenuViews.ItemDetail> items(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return menu.allItems(page, size);
    }

    @PostMapping("/food-items")
    @ResponseStatus(HttpStatus.CREATED)
    MenuViews.ItemDetail createItem(@AuthenticationPrincipal UUID admin, @Valid @RequestBody MenuInputs.Item input) {
        return menu.createItem(admin, input);
    }

    @PutMapping("/food-items/{id}")
    MenuViews.ItemDetail updateItem(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody MenuInputs.Item input) {
        return menu.updateItem(admin, id, input);
    }

    @PatchMapping("/food-items/{id}/availability")
    MenuViews.Item availability(@AuthenticationPrincipal UUID actor, @PathVariable UUID id,
            @Valid @RequestBody Availability input) {
        return menu.setAvailability(actor, id, input.available());
    }

    @DeleteMapping("/food-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteItem(@AuthenticationPrincipal UUID admin, @PathVariable UUID id) {
        menu.deleteItem(admin, id);
    }

    @GetMapping("/addons")
    List<MenuViews.AddonGroup> addons() {
        return menu.addonGroups();
    }

    @PostMapping("/addon-groups")
    @ResponseStatus(HttpStatus.CREATED)
    MenuViews.AddonGroup createGroup(@AuthenticationPrincipal UUID admin,
            @Valid @RequestBody MenuInputs.AddonGroup input) {
        return menu.createGroup(admin, input);
    }

    @PutMapping("/addon-groups/{id}")
    MenuViews.AddonGroup updateGroup(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody MenuInputs.AddonGroup input) {
        return menu.updateGroup(admin, id, input);
    }

    @PostMapping("/addons")
    @ResponseStatus(HttpStatus.CREATED)
    MenuViews.Addon createAddon(@AuthenticationPrincipal UUID admin, @Valid @RequestBody MenuInputs.Addon input) {
        return menu.createAddon(admin, input);
    }

    @PutMapping("/addons/{id}")
    MenuViews.Addon updateAddon(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody MenuInputs.Addon input) {
        return menu.updateAddon(admin, id, input);
    }
}
