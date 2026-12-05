package tn.isims.oliveconnect.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.AuthResponse;
import tn.isims.oliveconnect.dto.ChangePasswordRequest;
import tn.isims.oliveconnect.dto.LoginRequest;
import tn.isims.oliveconnect.dto.UpdateOwnProfileRequest;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthResponse me(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return authService.getCurrentUser(userDetails);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userDetails, request);
    }

    @PostMapping("/profile")
    public UserResponse updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateOwnProfileRequest request) {
        return authService.updateProfile(userDetails, request);
    }
}
