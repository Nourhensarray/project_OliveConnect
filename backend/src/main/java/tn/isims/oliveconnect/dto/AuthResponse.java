package tn.isims.oliveconnect.dto;

import java.util.List;

public record AuthResponse(
        String token,
        String type,
        UserResponse user,
        List<String> droits
) {}
