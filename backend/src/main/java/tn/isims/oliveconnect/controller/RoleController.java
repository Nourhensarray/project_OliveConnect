package tn.isims.oliveconnect.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.CreateDroitRequest;
import tn.isims.oliveconnect.dto.DroitResponse;
import tn.isims.oliveconnect.dto.RoleConfigResponse;
import tn.isims.oliveconnect.dto.UpdateRolePermissionsRequest;
import tn.isims.oliveconnect.service.RoleService;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/roles")
    public List<RoleConfigResponse> getAllRoles() {
        return roleService.getAllRoles();
    }

    @PutMapping("/roles/{nom}")
    public RoleConfigResponse updateRole(
            @PathVariable String nom,
            @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return roleService.updateRole(nom, request);
    }

    @GetMapping("/droits")
    public List<DroitResponse> getAllDroits() {
        return roleService.getAllDroits();
    }

    @PostMapping("/droits")
    @ResponseStatus(HttpStatus.CREATED)
    public DroitResponse createDroit(@Valid @RequestBody CreateDroitRequest request) {
        return roleService.createDroit(request);
    }
}
