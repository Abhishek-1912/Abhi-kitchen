package com.abhikitchen.common.error;

import java.util.Map;

/** The one error shape of the API (PRD 14.10). */
public record ApiError(String code, String message, Map<String, String> fieldErrors) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Map.of());
    }
}
