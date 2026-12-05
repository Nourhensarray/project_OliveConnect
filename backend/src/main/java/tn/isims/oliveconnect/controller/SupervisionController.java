package tn.isims.oliveconnect.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.SupervisionResponse;
import tn.isims.oliveconnect.service.SupervisionService;

@RestController
@RequestMapping("/api/admin/supervision")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class SupervisionController {
    private final SupervisionService supervisionService;

    @GetMapping
    public SupervisionResponse status() { return supervisionService.status(); }

    @PostMapping("/sauvegardes")
    public SupervisionResponse.BackupInfo createBackup() { return supervisionService.createBackup(); }
}
