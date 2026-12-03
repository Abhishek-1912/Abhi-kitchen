package com.abhikitchen.categories.service;

import com.abhikitchen.categories.domain.FoodCategory;
import com.abhikitchen.categories.repository.FoodCategoryRepository;
import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

    private final FoodCategoryRepository repository;
    private final ApplicationEventPublisher events;
    private final AuditService audit;

    CategoryService(FoodCategoryRepository repository, ApplicationEventPublisher events, AuditService audit) {
        this.repository = repository;
        this.events = events;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> visible() {
        return repository.findByActiveTrueAndDeletedAtIsNullOrderBySortOrderAscNameAsc().stream()
                .map(CategoryService::view).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryView> all() {
        return repository.findByDeletedAtIsNullOrderBySortOrderAscNameAsc().stream().map(CategoryService::view).toList();
    }

    @Transactional(readOnly = true)
    public boolean exists(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id).isPresent();
    }

    @Transactional(readOnly = true)
    public boolean isVisible(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id).map(FoodCategory::isActive).orElse(false);
    }

    public CategoryView create(UUID adminId, CategoryInput input) {
        return save(adminId, new FoodCategory(), input, "CREATE_CATEGORY");
    }

    public CategoryView update(UUID adminId, UUID id, CategoryInput input) {
        return save(adminId, require(id), input, "UPDATE_CATEGORY");
    }

    public void delete(UUID adminId, UUID id) {
        FoodCategory category = require(id);
        events.publishEvent(new CategoryDeleting(id));
        category.setDeletedAt(Instant.now());
        category.setActive(false);
        audit.record(adminId, "DELETE_CATEGORY", "FoodCategory", id);
    }

    private CategoryView save(UUID adminId, FoodCategory c, CategoryInput in, String action) {
        c.setName(in.name().trim());
        c.setImageUrl(in.imageUrl());
        c.setActive(in.active());
        c.setSortOrder(in.sortOrder() == null ? 0 : in.sortOrder());
        FoodCategory saved = repository.saveAndFlush(c);
        audit.record(adminId, action, "FoodCategory", saved.getId());
        return view(saved);
    }

    private FoodCategory require(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found"));
    }

    private static CategoryView view(FoodCategory c) {
        return new CategoryView(c.getId(), c.getName(), c.getImageUrl(), c.isActive(), c.getSortOrder());
    }
}
