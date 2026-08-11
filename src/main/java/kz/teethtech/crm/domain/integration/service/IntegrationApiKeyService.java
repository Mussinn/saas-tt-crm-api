package kz.teethtech.crm.domain.integration.service;

import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.entity.IntegrationApiKey;
import kz.teethtech.crm.domain.integration.exception.IncomingRequestBusinessException;
import kz.teethtech.crm.domain.integration.exception.IntegrationAuthenticationException;
import kz.teethtech.crm.domain.integration.repository.IntegrationApiKeyRepository;
import kz.teethtech.crm.domain.integration.repository.IntegrationSourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.ZonedDateTime;
import java.util.*;

@Service @RequiredArgsConstructor
public class IntegrationApiKeyService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final IntegrationApiKeyRepository keys;
    private final IntegrationSourceRepository sources;
    @Value("${app.integrations.api-key:}") private String legacyKey;

    @Transactional
    public IntegrationApiKeyCreatedDto create(IntegrationApiKeyCreateDto request, UUID actorId) {
        String sourceCode = normalize(request.sourceCode());
        var source = sources.findByCodeAndActiveTrue(sourceCode)
                .orElseThrow(() -> new IncomingRequestBusinessException("Источник не найден или отключён: " + sourceCode));
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String secret = "tt_" + sourceCode.toLowerCase(Locale.ROOT) + "_"
                + Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        IntegrationApiKey key = new IntegrationApiKey();
        key.setSource(source);
        key.setName(request.name().trim());
        key.setKeyPrefix(secret.substring(0, Math.min(16, secret.length())));
        key.setKeyHash(hash(secret));
        key.setExpiresAt(request.expiresAt());
        key.setCreatedBy(actorId);
        IntegrationApiKey saved = keys.save(key);
        return new IntegrationApiKeyCreatedDto(dto(saved), secret);
    }

    @Transactional(readOnly = true)
    public List<IntegrationApiKeyDto> getAll() {
        return keys.findAllByOrderByCreatedAtDesc().stream().map(this::dto).toList();
    }

    @Transactional
    public void revoke(UUID id) {
        IntegrationApiKey key = keys.findById(id)
                .orElseThrow(() -> new IncomingRequestBusinessException("Ключ интеграции не найден"));
        key.setActive(false);
        key.setRevokedAt(ZonedDateTime.now());
    }

    @Transactional
    public void verify(String supplied, String requestedSourceCode) {
        if (supplied == null || supplied.isBlank()) throw invalid();
        String sourceCode = normalize(requestedSourceCode);
        Optional<IntegrationApiKey> stored = keys.findByKeyHashAndActiveTrueAndRevokedAtIsNull(hash(supplied));
        if (stored.isPresent()) {
            IntegrationApiKey key = stored.get();
            ZonedDateTime now = ZonedDateTime.now();
            if (!key.getSource().getCode().equals(sourceCode)
                    || (key.getExpiresAt() != null && !key.getExpiresAt().isAfter(now))) throw invalid();
            key.setLastUsedAt(now);
            return;
        }
        if (legacyKey == null || legacyKey.isBlank() || !MessageDigest.isEqual(
                legacyKey.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) throw invalid();
    }

    private IntegrationAuthenticationException invalid() {
        return new IntegrationAuthenticationException();
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private String normalize(String value) {
        if (value == null) throw new IncomingRequestBusinessException("Источник интеграции обязателен");
        return value.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }

    private IntegrationApiKeyDto dto(IntegrationApiKey key) {
        return new IntegrationApiKeyDto(key.getId(), key.getSource().getCode(), key.getName(), key.getKeyPrefix(),
                key.isActive(), key.getExpiresAt(), key.getLastUsedAt(), key.getCreatedAt(), key.getRevokedAt());
    }
}
