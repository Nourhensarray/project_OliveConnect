package tn.isims.oliveconnect.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import tn.isims.oliveconnect.dto.CapacitePressoirRequest;
import tn.isims.oliveconnect.dto.CapacitePressoirResponse;
import tn.isims.oliveconnect.service.CapacitePressoirService;
import java.util.List;

@RestController @RequestMapping("/api/pressoirs/capacites") @RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_PRESSOIR', 'RESPONSABLE_PRESSOIR')")
public class CapacitePressoirController {
    private final CapacitePressoirService service;
    @GetMapping public List<CapacitePressoirResponse> lister() { return service.lister(); }
    @PutMapping public ResponseEntity<CapacitePressoirResponse> enregistrer(@Valid @RequestBody CapacitePressoirRequest request) {
        return ResponseEntity.ok(service.enregistrer(request));
    }
}
