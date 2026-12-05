package tn.isims.oliveconnect.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import tn.isims.oliveconnect.dto.AdhesionDto;
import tn.isims.oliveconnect.dto.UserResponse;
import tn.isims.oliveconnect.entity.Adhesion;
import tn.isims.oliveconnect.entity.Role;
import tn.isims.oliveconnect.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return toResponse(user, user.getRole() != null ? user.getRole().getLibelle() : null);
    }

    public static UserResponse toResponse(User user, String roleLibelle) {
        AdhesionDto adhesionDto = null;
        if (user.getAdhesion() != null) {
            adhesionDto = new AdhesionDto(
                    user.getAdhesion().getNumeroAdherent(),
                    user.getAdhesion().getAdresse(),
                    user.getAdhesion().getDateAdhesion()
            );
        }

        return new UserResponse(
                user.getId(),
                user.getNom(),
                user.getPrenom(),
                user.getEmail(),
                user.getTelephone(),
                user.getRole(),
                roleLibelle,
                user.isActif(),
                user.getDateCreation(),
                adhesionDto,
                user.getPressoirId() == null ? null : user.getPressoirId().toHexString()
        );
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static Adhesion buildAdhesion(
            Role role,
            String numeroAdherent,
            String adresse,
            Adhesion existing) {
        if (role != Role.AGRICULTEUR) {
            return null;
        }

        String num = trimToNull(numeroAdherent);
        if (num == null) {
            num = existing != null && existing.getNumeroAdherent() != null
                    ? existing.getNumeroAdherent()
                    : "ADH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        }

        String addr = trimToNull(adresse);
        if (addr == null && existing != null) {
            addr = existing.getAdresse();
        }

        Instant dateAdhesion = existing != null && existing.getDateAdhesion() != null
                ? existing.getDateAdhesion()
                : Instant.now();

        return new Adhesion(num, addr, dateAdhesion);
    }
}
