package tn.isims.oliveconnect.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.PressoirResponse;
import tn.isims.oliveconnect.service.PressoirService;

import java.util.List;

@RestController
@RequestMapping("/api/pressoirs")
@RequiredArgsConstructor
public class PressoirController {

    private final PressoirService pressoirService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<PressoirResponse>> listerPressoirs() {
        return ResponseEntity.ok(pressoirService.listerPressoirs());
    }
}
