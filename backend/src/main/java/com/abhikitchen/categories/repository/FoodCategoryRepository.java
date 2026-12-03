package com.abhikitchen.categories.repository;

import com.abhikitchen.categories.domain.FoodCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodCategoryRepository extends JpaRepository<FoodCategory, UUID> {

    List<FoodCategory> findByDeletedAtIsNullOrderBySortOrderAscNameAsc();

    List<FoodCategory> findByActiveTrueAndDeletedAtIsNullOrderBySortOrderAscNameAsc();

    Optional<FoodCategory> findByIdAndDeletedAtIsNull(UUID id);
}
