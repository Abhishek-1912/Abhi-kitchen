package com.abhikitchen.menu.service;

import com.abhikitchen.categories.service.CategoryDeleting;
import com.abhikitchen.categories.service.CategoryService;
import com.abhikitchen.categories.service.CategoryView;
import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.menu.domain.FoodAddon;
import com.abhikitchen.menu.domain.FoodAddonGroup;
import com.abhikitchen.menu.domain.FoodItem;
import com.abhikitchen.menu.domain.FoodItemAddon;
import com.abhikitchen.menu.repository.FoodAddonGroupRepository;
import com.abhikitchen.menu.repository.FoodAddonRepository;
import com.abhikitchen.menu.repository.FoodItemAddonRepository;
import com.abhikitchen.menu.repository.FoodItemRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MenuService implements MenuPricing {

    private static final Sort BY_NAME = Sort.by("name", "id");
    private static final List<Boolean> EITHER = List.of(true, false);
    private static final int POPULAR = 20;

    private final FoodItemRepository items;
    private final FoodAddonRepository addons;
    private final FoodAddonGroupRepository groups;
    private final FoodItemAddonRepository links;
    private final CategoryService categories;
    private final AuditService audit;
    private final ObjectProvider<PopularDishes> popularity;

    MenuService(FoodItemRepository items, FoodAddonRepository addons, FoodAddonGroupRepository groups,
            FoodItemAddonRepository links, CategoryService categories, AuditService audit, ObjectProvider<PopularDishes> popularity) {
        this.items = items;
        this.addons = addons;
        this.groups = groups;
        this.links = links;
        this.categories = categories;
        this.audit = audit;
        this.popularity = popularity;
    }

    // ----- customers -----

    /** Dishes in active categories. Unavailable dishes are listed and marked. */
    @Transactional(readOnly = true)
    public PageResponse<MenuViews.Item> browse(UUID categoryId, Boolean veg, Boolean featured, String query,
            int page, int size) {
        Set<UUID> visible = categories.visible().stream().map(CategoryView::id).collect(Collectors.toSet());
        if (categoryId != null) {
            visible.retainAll(Set.of(categoryId));
        }
        var request = PageResponse.request(page, size, BY_NAME);
        Page<FoodItem> found = visible.isEmpty() ? Page.empty(request) : items.browse(visible,
                veg == null ? EITHER : List.of(veg), featured == null ? EITHER : List.of(featured),
                pattern(query), request);
        return PageResponse.of(found, list -> list.stream().map(MenuService::view).toList());
    }

    /** The dishes ordered most lately, most popular first. Empty until orders have been delivered. */
    @Transactional(readOnly = true)
    public PageResponse<MenuViews.Item> popular(UUID categoryId, Boolean veg, Boolean featured, int page, int size) {
        List<UUID> ranked = popularity.getObject().mostOrdered(POPULAR);
        Map<UUID, FoodItem> byId = items.findAllById(ranked).stream()
                .collect(Collectors.toMap(FoodItem::getId, f -> f));
        Set<UUID> visible = categories.visible().stream().map(CategoryView::id).collect(Collectors.toSet());
        List<FoodItem> shown = ranked.stream().map(byId::get)
                .filter(f -> f != null && f.getDeletedAt() == null && visible.contains(f.getCategoryId()))
                .filter(f -> categoryId == null || categoryId.equals(f.getCategoryId()))
                .filter(f -> veg == null || veg == f.isVeg())
                .filter(f -> featured == null || featured == f.isFeatured())
                .toList();
        var request = PageResponse.request(page, size, BY_NAME);
        int from = (int) Math.min(request.getOffset(), shown.size());
        int to = Math.min(from + request.getPageSize(), shown.size());
        return PageResponse.of(new PageImpl<>(shown.subList(from, to), request, shown.size()),
                list -> list.stream().map(MenuService::view).toList());
    }

    @Transactional(readOnly = true)
    public MenuViews.ItemDetail detail(UUID id) {
        FoodItem item = items.findByIdAndDeletedAtIsNull(id)
                .filter(f -> categories.isVisible(f.getCategoryId()))
                .orElseThrow(MenuService::itemNotFound);
        return new MenuViews.ItemDetail(view(item), groupViews(linkedAddons(id), FoodAddon::isActive));
    }

    @Override
    @Transactional(readOnly = true)
    public Selection price(UUID foodItemId, Set<UUID> addonIds) {
        FoodItem item = items.findById(foodItemId).orElseThrow(MenuService::itemNotFound);
        Map<UUID, FoodAddon> offered = linkedAddons(foodItemId).stream()
                .filter(FoodAddon::isActive)
                .collect(Collectors.toMap(FoodAddon::getId, a -> a));
        List<FoodAddon> chosen = addonIds.stream().filter(offered::containsKey).map(offered::get)
                .sorted(Comparator.comparing(FoodAddon::getName)).toList();
        String code = null;
        String problem = null;
        if (item.getDeletedAt() != null || !item.isAvailability() || !categories.isVisible(item.getCategoryId())) {
            code = "ITEM_UNAVAILABLE";
            problem = item.getName() + " is not available right now";
        } else if (chosen.size() != addonIds.size()) {
            code = "ADDON_UNAVAILABLE";
            problem = "A chosen add-on is no longer offered";
        } else {
            for (FoodAddonGroup group : groups.findAllById(
                    offered.values().stream().map(FoodAddon::getGroupId).distinct().toList())) {
                long picked = chosen.stream().filter(a -> a.getGroupId().equals(group.getId())).count();
                if (picked < group.getMinSelect() || picked > group.getMaxSelect()) {
                    code = "ADDON_CHOICE_INVALID";
                    problem = group.getName() + ": choose " + (group.getMinSelect() == group.getMaxSelect()
                            ? String.valueOf(group.getMinSelect())
                            : group.getMinSelect() + " to " + group.getMaxSelect());
                    break;
                }
            }
        }
        BigDecimal unit = chosen.stream().map(FoodAddon::getPrice).reduce(item.getPrice(), BigDecimal::add);
        return new Selection(item.getId(), item.getName(), item.getImageUrl(), unit,
                chosen.stream().map(a -> new Selection.Extra(a.getId(), a.getName(), a.getPrice())).toList(),
                code, problem);
    }

    // ----- admin: dishes -----

    @Transactional(readOnly = true)
    public PageResponse<MenuViews.ItemDetail> allItems(int page, int size) {
        return PageResponse.of(items.findByDeletedAtIsNull(PageResponse.request(page, size, BY_NAME)),
                list -> list.stream()
                        .map(f -> new MenuViews.ItemDetail(view(f), groupViews(linkedAddons(f.getId()), a -> true)))
                        .toList());
    }

    public MenuViews.ItemDetail createItem(UUID adminId, MenuInputs.Item input) {
        return saveItem(adminId, new FoodItem(), input, "CREATE_FOOD_ITEM");
    }

    public MenuViews.ItemDetail updateItem(UUID adminId, UUID id, MenuInputs.Item input) {
        return saveItem(adminId, requireItem(id), input, "UPDATE_FOOD_ITEM");
    }

    public MenuViews.Item setAvailability(UUID actorId, UUID id, boolean available) {
        FoodItem item = requireItem(id);
        item.setAvailability(available);
        audit.record(actorId, available ? "MARK_AVAILABLE" : "MARK_UNAVAILABLE", "FoodItem", id);
        return view(item);
    }

    public void deleteItem(UUID adminId, UUID id) {
        FoodItem item = requireItem(id);
        item.setDeletedAt(Instant.now());
        item.setAvailability(false);
        audit.record(adminId, "DELETE_FOOD_ITEM", "FoodItem", id);
    }

    @EventListener
    void refuseDeletingUsedCategory(CategoryDeleting event) {
        if (!items.findByCategoryIdAndDeletedAtIsNull(event.categoryId()).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_NOT_EMPTY",
                    "Move or delete the dishes in this category first");
        }
    }

    private MenuViews.ItemDetail saveItem(UUID adminId, FoodItem item, MenuInputs.Item in, String action) {
        if (!categories.exists(in.categoryId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_NOT_FOUND", "Choose an existing category");
        }
        if (addons.findAllById(in.addonIds()).size() != in.addonIds().size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ADDON_NOT_FOUND", "Choose existing add-ons");
        }
        item.setCategoryId(in.categoryId());
        item.setName(in.name().trim());
        item.setDescription(in.description());
        item.setPrice(in.price());
        item.setImageUrl(in.imageUrl());
        item.setVeg(in.veg());
        item.setAvailability(in.available());
        item.setPreparationTimeMin(in.preparationTimeMin());
        item.setFeatured(in.featured());
        UUID id = items.saveAndFlush(item).getId();
        links.unlinkAll(id);
        links.saveAllAndFlush(in.addonIds().stream().map(addonId -> {
            FoodItemAddon link = new FoodItemAddon();
            link.setFoodItemId(id);
            link.setAddonId(addonId);
            return link;
        }).toList());
        audit.record(adminId, action, "FoodItem", id);
        return new MenuViews.ItemDetail(view(requireItem(id)), groupViews(linkedAddons(id), a -> true));
    }

    // ----- admin: add-ons -----

    @Transactional(readOnly = true)
    public List<MenuViews.AddonGroup> addonGroups() {
        Map<UUID, List<FoodAddon>> byGroup = addons.findAll(BY_NAME).stream()
                .collect(Collectors.groupingBy(FoodAddon::getGroupId));
        return groups.findAll(BY_NAME).stream()
                .map(g -> group(g, byGroup.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    public MenuViews.AddonGroup createGroup(UUID adminId, MenuInputs.AddonGroup input) {
        return saveGroup(adminId, new FoodAddonGroup(), input, "CREATE_ADDON_GROUP");
    }

    public MenuViews.AddonGroup updateGroup(UUID adminId, UUID id, MenuInputs.AddonGroup input) {
        return saveGroup(adminId, requireGroup(id), input, "UPDATE_ADDON_GROUP");
    }

    public MenuViews.Addon createAddon(UUID adminId, MenuInputs.Addon input) {
        return saveAddon(adminId, new FoodAddon(), input, "CREATE_ADDON");
    }

    public MenuViews.Addon updateAddon(UUID adminId, UUID id, MenuInputs.Addon input) {
        FoodAddon addon = addons.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ADDON_NOT_FOUND", "Add-on not found"));
        return saveAddon(adminId, addon, input, "UPDATE_ADDON");
    }

    private MenuViews.AddonGroup saveGroup(UUID adminId, FoodAddonGroup group, MenuInputs.AddonGroup in, String action) {
        if (in.maxSelect() < in.minSelect()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SELECTION_LIMITS",
                    "The maximum cannot be below the minimum");
        }
        group.setName(in.name().trim());
        group.setMinSelect(in.minSelect());
        group.setMaxSelect(in.maxSelect());
        FoodAddonGroup saved = groups.saveAndFlush(group);
        audit.record(adminId, action, "FoodAddonGroup", saved.getId());
        return group(saved, addons.findAll(BY_NAME).stream()
                .filter(a -> a.getGroupId().equals(saved.getId())).toList());
    }

    private MenuViews.Addon saveAddon(UUID adminId, FoodAddon addon, MenuInputs.Addon in, String action) {
        requireGroup(in.groupId());
        addon.setGroupId(in.groupId());
        addon.setName(in.name().trim());
        addon.setPrice(in.price());
        addon.setActive(in.active());
        FoodAddon saved = addons.saveAndFlush(addon);
        audit.record(adminId, action, "FoodAddon", saved.getId());
        return view(saved);
    }

    // ----- shared -----

    private List<FoodAddon> linkedAddons(UUID itemId) {
        return addons.findAllById(
                links.findByFoodItemIdIn(List.of(itemId)).stream().map(FoodItemAddon::getAddonId).toList());
    }

    private List<MenuViews.AddonGroup> groupViews(Collection<FoodAddon> linked, Predicate<FoodAddon> include) {
        Map<UUID, List<FoodAddon>> byGroup = linked.stream().filter(include)
                .sorted(Comparator.comparing(FoodAddon::getName))
                .collect(Collectors.groupingBy(FoodAddon::getGroupId, LinkedHashMap::new, Collectors.toList()));
        return groups.findAllById(byGroup.keySet()).stream()
                .sorted(Comparator.comparing(FoodAddonGroup::getName))
                .map(g -> group(g, byGroup.get(g.getId())))
                .toList();
    }

    private static MenuViews.AddonGroup group(FoodAddonGroup g, List<FoodAddon> members) {
        return new MenuViews.AddonGroup(g.getId(), g.getName(), g.getMinSelect(), g.getMaxSelect(),
                new ArrayList<>(members).stream().map(MenuService::view).toList());
    }

    private static MenuViews.Addon view(FoodAddon a) {
        return new MenuViews.Addon(a.getId(), a.getGroupId(), a.getName(), Money.format(a.getPrice()), a.isActive());
    }

    private static MenuViews.Item view(FoodItem f) {
        return new MenuViews.Item(f.getId(), f.getCategoryId(), f.getName(), f.getDescription(),
                Money.format(f.getPrice()), f.getImageUrl(), f.isVeg(), f.isAvailability(), f.getPreparationTimeMin(),
                f.isFeatured());
    }

    private static String pattern(String query) {
        if (query == null || query.isBlank()) {
            return "%";
        }
        return "%" + query.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private FoodItem requireItem(UUID id) {
        return items.findByIdAndDeletedAtIsNull(id).orElseThrow(MenuService::itemNotFound);
    }

    private FoodAddonGroup requireGroup(UUID id) {
        return groups.findById(id).orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "ADDON_GROUP_NOT_FOUND", "Add-on group not found"));
    }

    private static ApiException itemNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "FOOD_ITEM_NOT_FOUND", "Dish not found");
    }
}
