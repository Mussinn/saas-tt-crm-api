package kz.teethtech.crm.domain.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.ZonedDateTime;
import java.util.Map;

@Schema(description = "Единый формат входящей заявки от Telegram, Instagram, сайта или другой интеграции")
public record IncomingRequestCreateDto(
        @Schema(example = "TELEGRAM") @NotBlank String sourceCode,
        @Schema(description = "Уникальный ID сообщения во внешней системе", example = "message-983742") @NotBlank @Size(max = 255) String externalId,
        @Schema(example = "Иван") @Size(max = 255) String customerName,
        @Schema(example = "+77011234567") @Size(max = 50) String phone,
        @Schema(example = "@ivan_dent") @Size(max = 255) String username,
        @Schema(example = "Нужно изготовить коронку на 26 зуб") @NotBlank String message,
        String clinicName,
        String doctorName,
        String patientName,
        String workTypeText,
        ZonedDateTime desiredDeadline,
        ZonedDateTime externalCreatedAt,
        @Schema(description = "Дополнительные исходные данные интеграции") Map<String, Object> metadata
) {}
