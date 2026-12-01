package tn.isims.oliveconnect.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.RegisterRequest;
import tn.isims.oliveconnect.dto.ResetPasswordRequest;
import tn.isims.oliveconnect.dto.UpdateUserRequest;
import tn.isims.oliveconnect.dto.UpdateUserRoleRequest;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.UserService;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody RegisterRequest request) {
        return userService.create(request);
    }

    @GetMapping
    public List<UserResponse> getAll(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean actif,
            @RequestParam(required = false) String search) {
        return userService.getAll(role, actif, search);
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable String id) {
        return userService.getById(id);
    }

    @PutMapping("/{id}")
    public UserResponse update(
            @PathVariable String id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        String currentEmail = currentUser != null ? currentUser.getUsername() : "";
        return userService.update(id, request, currentEmail);
    }

    @PatchMapping("/{id}/role")
    public UserResponse updateRole(
            @PathVariable String id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        String currentEmail = currentUser != null ? currentUser.getUsername() : "";
        return userService.updateRole(id, request.role(), currentEmail);
    }

    @PatchMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(
            @PathVariable String id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        String currentEmail = currentUser != null ? currentUser.getUsername() : "";
        userService.deactivate(id, currentEmail);
    }

    @PatchMapping("/{id}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@PathVariable String id) {
        userService.activate(id);
    }

    @PatchMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(
            @PathVariable String id,
            @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.newPassword());
    }
}
