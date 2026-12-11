package com.iams.announcement.dto;

import com.iams.announcement.entity.Role;

public record UserSummaryResponse(
        Long id,
        String fullName,
        String email,
        Role role
) {
}
