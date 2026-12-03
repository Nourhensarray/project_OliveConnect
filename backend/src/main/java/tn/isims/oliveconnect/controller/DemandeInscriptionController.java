package tn.isims.oliveconnect.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import tn.isims.oliveconnect.dto.DemandeInscriptionResponse;
import tn.isims.oliveconnect.dto.RefuserDemandeInscriptionRequest;
import tn.isims.oliveconnect.dto.ValiderDemandeInscriptionRequest;
import tn.isims.oliveconnect.entity.StatutInscription;
import tn.isims.oliveconnect.security.CustomUserDetails;
import tn.isims.oliveconnect.service.DemandeInscriptionService;

@RestController
@RequestMapping("/api/inscriptions")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
public class DemandeInscriptionController {

    private final DemandeInscriptionService demandeService;

    public DemandeInscriptionController(DemandeInscriptionService demandeService) {
        this.demandeService = demandeService;
    }

    @GetMapping
    public List<DemandeInscriptionResponse> lister(
            @RequestParam(required = false) StatutInscription statut) {
        return demandeService.lister(statut);
    }

    @PatchMapping("/{id}/valider")
    public DemandeInscriptionResponse valider(
            @PathVariable String id,
            @Valid @RequestBody ValiderDemandeInscriptionRequest request,
            @AuthenticationPrincipal CustomUserDetails administrateur) {
        return demandeService.valider(id, request, administrateur.getUser().getId());
    }

    @PatchMapping("/{id}/refuser")
    @ResponseStatus(HttpStatus.OK)
    public DemandeInscriptionResponse refuser(
            @PathVariable String id,
            @Valid @RequestBody RefuserDemandeInscriptionRequest request,
            @AuthenticationPrincipal CustomUserDetails administrateur) {
        return demandeService.refuser(id, request, administrateur.getUser().getId());
    }
}
