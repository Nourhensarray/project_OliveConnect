package tn.isims.oliveconnect.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.isims.oliveconnect.entity.CibleImport;
public record ImportConfigurationRequest(@NotNull CibleImport cible, @NotBlank String fichier, @NotBlank String periodicite, boolean actif) {}
