package com.iams.announcement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AnnouncementRequest(
        @NotBlank(message = "Title is required.")
        @Size(max = 200, message = "Title must not exceed 200 characters.")
        String title,

        @NotBlank(message = "Description is required.")
        @Size(max = 5000, message = "Description must not exceed 5000 characters.")
        String description,

        @NotNull(message = "Expiry date is required.")
        LocalDate expiryDate,

        Boolean visible
) {
}
