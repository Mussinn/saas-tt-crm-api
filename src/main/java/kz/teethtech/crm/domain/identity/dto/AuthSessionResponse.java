package kz.teethtech.crm.domain.identity.dto;

import java.util.Set;
import java.util.UUID;

public record AuthSessionResponse(UUID userId, String email, String accessToken,
                                  String refreshToken, long accessExpiresInMs, Set<String> roles) {}
