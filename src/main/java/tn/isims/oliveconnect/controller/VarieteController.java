package tn.isims.oliveconnect.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.VarieteResponse;
import tn.isims.oliveconnect.service.VarieteService;

import java.util.List;

@RestController
@RequestMapping("/api/varietes")
@RequiredArgsConstructor
public class VarieteController {

    private final VarieteService varieteService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<VarieteResponse>> listerVarietes() {
        return ResponseEntity.ok(varieteService.listerVarietes());
    }
}
