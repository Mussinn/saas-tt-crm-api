package kz.teethtech.crm.domain.integration.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import kz.teethtech.crm.domain.identity.entity.User;
import kz.teethtech.crm.domain.identity.exception.UserNotFoundException;
import kz.teethtech.crm.domain.identity.repository.UserRepository;
import kz.teethtech.crm.domain.integration.dto.*;
import kz.teethtech.crm.domain.integration.entity.*;
import kz.teethtech.crm.domain.integration.exception.*;
import kz.teethtech.crm.domain.integration.repository.*;
import kz.teethtech.crm.domain.order.dto.OrderListResponseDto;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.repository.OrderRepository;
import kz.teethtech.crm.domain.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.*;

@Service @RequiredArgsConstructor
public class IncomingRequestService {
    private final IncomingRequestRepository requests;
    private final IntegrationSourceRepository sources;
    private final IncomingRequestStatusRepository statuses;
    private final UserRepository users;
    private final OrderRepository orders;
    private final OrderService orderService;
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final IntegrationApiKeyService apiKeyService;

    @Transactional
    public IncomingRequestCreatedDto createExternal(String apiKey, IncomingRequestCreateDto dto) {
        String sourceCode = normalize(dto.sourceCode());
        apiKeyService.verify(apiKey, sourceCode);
        return createTrusted(dto);
    }

    @Transactional
    public IncomingRequestCreatedDto createTrusted(IncomingRequestCreateDto dto) {
        String sourceCode = normalize(dto.sourceCode());
        sources.findByCodeAndActiveTrue(sourceCode)
                .orElseThrow(() -> new IncomingRequestBusinessException("Источник интеграции не найден или отключён: " + sourceCode));
        IncomingRequestStatus initial = statuses.findByInitialTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен начальный статус входящих заявок"));

        Optional<IncomingRequest> existing = requests.findBySourceCodeAndExternalId(sourceCode, dto.externalId());
        if (existing.isPresent()) return created(existing.get(), true);

        UUID id = UUID.randomUUID();
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("id", id).addValue("source", sourceCode).addValue("externalId", dto.externalId())
                .addValue("status", initial.getCode()).addValue("customerName", dto.customerName())
                .addValue("phone", dto.phone()).addValue("username", dto.username()).addValue("message", dto.message())
                .addValue("clinicName", dto.clinicName()).addValue("doctorName", dto.doctorName())
                .addValue("patientName", dto.patientName()).addValue("workTypeText", dto.workTypeText())
                .addValue("deadline", dto.desiredDeadline() == null ? null : dto.desiredDeadline().toOffsetDateTime())
                .addValue("externalCreatedAt", dto.externalCreatedAt() == null ? null : dto.externalCreatedAt().toOffsetDateTime())
                .addValue("rawPayload", json(dto.metadata()));
        int inserted = jdbc.update("""
                INSERT INTO t_incoming_requests
                  (id, source_code, external_id, status_code, customer_name, phone, username, message,
                   clinic_name, doctor_name, patient_name, work_type_text, desired_deadline,
                   external_created_at, raw_payload, created_at, updated_at)
                VALUES (:id, :source, :externalId, :status, :customerName, :phone, :username, :message,
                        :clinicName, :doctorName, :patientName, :workTypeText, :deadline,
                        :externalCreatedAt, :rawPayload, NOW(), NOW())
                ON CONFLICT (source_code, external_id) DO NOTHING
                """, p);
        IncomingRequest saved = requests.findBySourceCodeAndExternalId(sourceCode, dto.externalId())
                .orElseThrow(() -> new IllegalStateException("Не удалось сохранить входящую заявку"));
        return created(saved, inserted == 0);
    }

    @Transactional(readOnly = true)
    public Slice<IncomingRequestDto> getAll(String statusCode, Pageable pageable) {
        Slice<IncomingRequest> result = statusCode == null || statusCode.isBlank()
                ? requests.findAllByOrderByCreatedAtDesc(pageable)
                : requests.findAllByStatusCodeOrderByCreatedAtDesc(normalize(statusCode), pageable);
        return result.map(this::dto);
    }

    @Transactional(readOnly = true)
    public IncomingRequestDto get(UUID id) { return dto(find(id)); }

    @Transactional
    public IncomingRequestDto review(UUID id, UUID userId) {
        IncomingRequest r = lock(id);
        ensureOpen(r);
        r.setStatus(statuses.findByInReviewTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен статус рассмотрения заявки")));
        markProcessed(r, userId);
        return dto(r);
    }

    @Transactional
    public IncomingRequestDto reject(UUID id, UUID userId, IncomingRequestRejectDto request) {
        IncomingRequest r = lock(id);
        ensureOpen(r);
        r.setStatus(statuses.findByRejectedTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен статус отклонённой заявки")));
        r.setRejectionReason(request.reason());
        markProcessed(r, userId);
        return dto(r);
    }

    @Transactional
    public IncomingRequestAcceptedDto accept(UUID id, UUID userId, IncomingRequestAcceptDto request) {
        IncomingRequest r = lock(id);
        ensureOpen(r);
        OrderListResponseDto created = orderService.createOrder(request.order());
        Order order = orders.findById(created.id()).orElseThrow();
        r.setCreatedOrder(order);
        r.setDispatcherComment(request.dispatcherComment());
        r.setStatus(statuses.findByAcceptedTrueAndActiveTrue()
                .orElseThrow(() -> new IllegalStateException("Не настроен статус принятой заявки")));
        markProcessed(r, userId);
        return new IncomingRequestAcceptedDto(r.getId(), created.id(), created.orderNumber(), r.getStatus().getCode());
    }

    public List<IntegrationDictionaryDto> getSources() {
        return sources.findAllByOrderByNameAsc().stream().map(s -> new IntegrationDictionaryDto(s.getCode(), s.getName(), s.isActive())).toList();
    }

    public List<IntegrationDictionaryDto> getStatuses() {
        return statuses.findAllByOrderByNameAsc().stream().map(s -> new IntegrationDictionaryDto(s.getCode(), s.getName(), s.isActive())).toList();
    }

    private IncomingRequest find(UUID id) { return requests.findDetailedById(id).orElseThrow(() -> new IncomingRequestNotFoundException(id)); }
    private IncomingRequest lock(UUID id) { return requests.findForUpdateById(id).orElseThrow(() -> new IncomingRequestNotFoundException(id)); }
    private void ensureOpen(IncomingRequest r) { if (r.getStatus().isTerminal()) throw new IncomingRequestBusinessException("Заявка уже обработана: " + r.getStatus().getCode()); }
    private void markProcessed(IncomingRequest r, UUID userId) {
        User user = users.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        r.setProcessedBy(user);
        r.setProcessedAt(ZonedDateTime.now());
    }
    private String normalize(String s) { return s.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_"); }
    private String json(Object value) { try { return value == null ? null : objectMapper.writeValueAsString(value); } catch (JsonProcessingException e) { throw new IncomingRequestBusinessException("Некорректные metadata"); } }
    private IncomingRequestCreatedDto created(IncomingRequest r, boolean duplicate) { return new IncomingRequestCreatedDto(r.getId(), r.getStatus().getCode(), duplicate, r.getCreatedAt()); }
    private IncomingRequestDto dto(IncomingRequest r) { return new IncomingRequestDto(r.getId(),r.getSource().getCode(),r.getSource().getName(),r.getExternalId(),r.getStatus().getCode(),r.getStatus().getName(),r.getStatus().isTerminal(),r.getCustomerName(),r.getPhone(),r.getUsername(),r.getMessage(),r.getClinicName(),r.getDoctorName(),r.getPatientName(),r.getWorkTypeText(),r.getDesiredDeadline(),r.getExternalCreatedAt(),r.getDispatcherComment(),r.getRejectionReason(),r.getProcessedBy()==null?null:r.getProcessedBy().getId(),r.getProcessedBy()==null?null:r.getProcessedBy().getName(),r.getProcessedAt(),r.getCreatedOrder()==null?null:r.getCreatedOrder().getId(),r.getCreatedAt(),r.getUpdatedAt()); }
}
