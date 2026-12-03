package com.abhikitchen.menu.repository;

import com.abhikitchen.menu.domain.FoodItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FoodItemRepository extends JpaRepository<FoodItem, UUID> {

    List<FoodItem> findByCategoryIdAndDeletedAtIsNull(UUID categoryId);

    Optional<FoodItem> findByIdAndDeletedAtIsNull(UUID id);

    Page<FoodItem> findByDeletedAtIsNull(Pageable pageable);

    @Query("select f from FoodItem f where f.deletedAt is null and f.categoryId in ?1 "
            + "and f.isVeg in ?2 and f.isFeatured in ?3 "
            + "and (lower(f.name) like ?4 escape '!' or lower(coalesce(f.description, '')) like ?4 escape '!')")
    Page<FoodItem> browse(Collection<UUID> categoryIds, Collection<Boolean> veg, Collection<Boolean> featured,
            String pattern, Pageable pageable);
}
