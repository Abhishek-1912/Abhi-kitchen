package com.abhikitchen.coupons.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class BannerViews {

    public record Banner(UUID id, String title, String imageUrl, boolean active, int sortOrder) {
    }

    public record Input(
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 500)
            @Pattern(regexp = "https://\\S+|http://(localhost|127\\.0\\.0\\.1|10(\\.\\d+){3}|192\\.168(\\.\\d+){2})(:\\d+)?/\\S*",
                    message = "Use an https address")
            String imageUrl,
            Boolean active,
            Integer sortOrder) {
    }

    private BannerViews() {
    }
}
