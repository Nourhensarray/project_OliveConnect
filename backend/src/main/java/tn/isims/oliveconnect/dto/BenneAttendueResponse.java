package tn.isims.oliveconnect.dto;

public record BenneAttendueResponse(
        String tourneeId,
        String codeTournee,
        String benneId,
        String codeBenne,
        double capaciteMax
) {
}
