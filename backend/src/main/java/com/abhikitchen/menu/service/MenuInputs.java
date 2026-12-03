package com.abhikitchen.menu.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

public final class MenuInputs {

    private MenuInputs() {
    }

    public record Item(
            @NotNull UUID categoryId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @Size(max = 500) @Pattern(regexp = "https://\\S+|http://(localhost|127\\.0\\.0\\.1|10(\\.\\d+){3}|192\\.168(\\.\\d+){2})(:\\d+)?/\\S*",
                    message = "Use an https address") String imageUrl,
            @NotNull Boolean veg,
            boolean available,
            @Min(1) @Max(600) int preparationTimeMin,
            boolean featured,
            @NotNull @Size(max = 50) Set<@NotNull UUID> addonIds) {
    }

    public record AddonGroup(
            @NotBlank @Size(max = 80) String name,
            @Min(0) @Max(20) int minSelect,
            @Min(1) @Max(20) int maxSelect) {
    }

    public record Addon(
            @NotNull UUID groupId,
            @NotBlank @Size(max = 80) String name,
            @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal price,
            boolean active) {
    }
}
