package com.library.lms.dto;

import lombok.Builder;

@Builder
public record AuthResponse(String token, String tokenType, Long expiresInSeconds) {
}
