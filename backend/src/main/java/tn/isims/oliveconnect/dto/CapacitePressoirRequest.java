package tn.isims.oliveconnect.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
public record CapacitePressoirRequest(@NotNull Instant dateApplication, @NotNull @PositiveOrZero Double capaciteDisponible) {}
