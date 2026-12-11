package com.iams.announcement.dto;

import java.time.Instant;
import java.time.LocalDate;

public record AnnouncementResponse(
        Long id,
        String title,
        String description,
        LocalDate expiryDate,
        boolean visible,
        boolean expired,
        boolean active,
        String status,
        String createdByName,
        Instant createdAt,
        Instant updatedAt
) {
}
