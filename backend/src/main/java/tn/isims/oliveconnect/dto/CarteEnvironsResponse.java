package tn.isims.oliveconnect.dto;

import java.time.Instant;
import java.util.List;

public record CarteEnvironsResponse(List<MeteoCarteResponse> meteo, List<AlerteCarteResponse> alertes) {
    public record MeteoCarteResponse(Instant dateMesure, LocalisationDto position, Double temperature,
                                    Double pluviometrie, Double vitesseVent, Boolean prevision) {}
    public record AlerteCarteResponse(String type, LocalisationDto position, Boolean urgente,
                                      String statut, Instant dateSignalement) {}
}
