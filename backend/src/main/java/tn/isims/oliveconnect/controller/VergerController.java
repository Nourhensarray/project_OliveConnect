package tn.isims.oliveconnect.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.CreateVergerRequest;
import tn.isims.oliveconnect.dto.VergerResponse;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.VergerService;

@RestController
@RequestMapping("/api/vergers")
public class VergerController {

    private final VergerService vergerService;

    public VergerController(VergerService vergerService) {
        this.vergerService = vergerService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('CONSULTER_TOUS_VERGERS', 'CONSULTER_SES_VERGERS')")
    public List<VergerResponse> getAccessibleVergers(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return vergerService.getAccessibleVergers(userDetails);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRATEUR') or hasAuthority('CONSULTER_SES_VERGERS')")
    public VergerResponse createVerger(
            @Valid @RequestBody CreateVergerRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return vergerService.createVerger(request, userDetails);
    }
}
