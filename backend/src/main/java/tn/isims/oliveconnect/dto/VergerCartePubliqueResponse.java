package tn.isims.oliveconnect.dto;

import java.util.List;

/** Public map fields only; deliberately excludes owner identifiers and operational details. */
public record VergerCartePubliqueResponse(
        LocalisationDto localisation,
        String statut,
        List<String> varietes,
        Double niveauMaturite
) {}
