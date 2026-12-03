package com.abhikitchen.categories.api;

import com.abhikitchen.categories.service.CategoryInput;
import com.abhikitchen.categories.service.CategoryService;
import com.abhikitchen.categories.service.CategoryView;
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
class CategoryController {

    private final CategoryService categories;

    CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @GetMapping("/categories")
    List<CategoryView> visible() {
        return categories.visible();
    }

    @GetMapping("/admin/categories")
    List<CategoryView> all() {
        return categories.all();
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    CategoryView create(@AuthenticationPrincipal UUID adminId, @Valid @RequestBody CategoryInput input) {
        return categories.create(adminId, input);
    }

    @PutMapping("/admin/categories/{id}")
    CategoryView update(@AuthenticationPrincipal UUID adminId, @PathVariable UUID id,
            @Valid @RequestBody CategoryInput input) {
        return categories.update(adminId, id, input);
    }

    @DeleteMapping("/admin/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal UUID adminId, @PathVariable UUID id) {
        categories.delete(adminId, id);
    }
}
