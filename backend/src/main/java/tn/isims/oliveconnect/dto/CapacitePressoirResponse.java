package tn.isims.oliveconnect.dto;
import java.time.Instant;
public record CapacitePressoirResponse(String id, String pressoirId, Instant dateApplication,
                                      Instant dateMaj, Double capaciteDisponible, String source) {}
