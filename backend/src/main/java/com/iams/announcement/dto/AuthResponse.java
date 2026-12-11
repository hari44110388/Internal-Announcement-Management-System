package com.iams.announcement.dto;

import com.iams.announcement.entity.Role;

public record AuthResponse(
        String token,
        Long id,
        String fullName,
        String email,
        Role role
) {
}
