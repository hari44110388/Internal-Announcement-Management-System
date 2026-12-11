package com.iams.announcement.dto;

import jakarta.validation.constraints.NotNull;

public record AnnouncementVisibilityRequest(
        @NotNull(message = "Visibility flag is required.")
        Boolean visible
) {
}
