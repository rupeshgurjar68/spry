package com.library.lms.service;

import com.library.lms.dto.AuthRequest;
import com.library.lms.dto.AuthResponse;

public interface AuthService {
    AuthResponse authenticate(AuthRequest request);
}
