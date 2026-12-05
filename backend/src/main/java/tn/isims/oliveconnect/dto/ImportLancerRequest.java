package tn.isims.oliveconnect.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.isims.oliveconnect.entity.CibleImport;
public record ImportLancerRequest(@NotNull CibleImport cible, @NotBlank String fichier) {}
