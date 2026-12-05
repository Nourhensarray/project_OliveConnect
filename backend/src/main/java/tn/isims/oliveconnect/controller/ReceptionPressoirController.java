package tn.isims.oliveconnect.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.isims.oliveconnect.dto.BenneAttendueResponse;
import tn.isims.oliveconnect.dto.ReceptionPressoirRequest;
import tn.isims.oliveconnect.dto.ReceptionPressoirResponse;
import tn.isims.oliveconnect.service.ReceptionPressoirService;

import java.util.List;

@RestController
@RequestMapping("/api/pressoirs/receptions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_RESPONSABLE_PRESSOIR', 'RESPONSABLE_PRESSOIR')")
public class ReceptionPressoirController {

    private final ReceptionPressoirService service;

    @GetMapping("/attendues")
    public List<BenneAttendueResponse> listerBennesAttendues() {
        return service.listerBennesAttendues();
    }

    @GetMapping
    public List<ReceptionPressoirResponse> listerReceptions() {
        return service.listerReceptions();
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ReceptionPressoirResponse enregistrer(@Valid @RequestBody ReceptionPressoirRequest request) {
        return service.enregistrer(request);
    }
}
