package com.documind.platform.auth;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** HTTP endpoints for authentication. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public endpoint that exchanges credentials for an access token. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
