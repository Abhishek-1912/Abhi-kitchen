package com.abhikitchen.categories.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryInput(
        @NotBlank @Size(max = 80) String name,
        @Size(max = 500) @Pattern(regexp = "https://\\S+|http://(localhost|127\\.0\\.0\\.1|10(\\.\\d+){3}|192\\.168(\\.\\d+){2})(:\\d+)?/\\S*",
                    message = "Use an https address") String imageUrl,
        boolean active,
        Integer sortOrder) {
}
