package kz.teethtech.crm.exception;

import kz.teethtech.crm.domain.warehouse.exception.WarehouseLockedException;
import kz.teethtech.crm.domain.identity.exception.InvalidRefreshSessionException;
import kz.teethtech.crm.domain.integration.exception.IntegrationAuthenticationException;
import kz.teethtech.crm.shared.exception.DomainBusinessException;
import kz.teethtech.crm.shared.exception.DomainNotFoundException;
import lombok.extern.slf4j.Slf4j; // Добавляем логгер
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Slf4j // Подключаем логирование Lombok
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidRefreshSessionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRefreshSession(InvalidRefreshSessionException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(
                LocalDateTime.now(), HttpStatus.UNAUTHORIZED.value(), "AUTH_401", ex.getMessage()));
    }

    @ExceptionHandler(IntegrationAuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrationAuthentication(IntegrationAuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(
                LocalDateTime.now(), HttpStatus.UNAUTHORIZED.value(), "INT_401", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        String detailedMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        return new ResponseEntity<>(new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "VAL_001",
                detailedMessage
        ), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DomainNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFoundException(DomainNotFoundException ex) {
        log.warn("Ресурс не найден: {}", ex.getMessage()); // Записываем в лог сервера

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "ENT_001",
                ex.getMessage()
        );
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        log.warn("Маршрут или статический ресурс не найден: {}", ex.getResourcePath());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "HTTP_404",
                "Запрошенный ресурс не найден"
        ));
    }

    @ExceptionHandler(DomainBusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(DomainBusinessException ex) {
        // Если у бизнес-ошибки есть первопричина (например, отвалился MinIO), логируем со stacktrace!
        if (ex.getCause() != null) {
            log.error("Системный сбой при выполнении бизнес-операции: {}", ex.getMessage(), ex.getCause());
        } else {
            log.warn("Нарушение бизнес-правила: {}", ex.getMessage());
        }

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "BUS_001",
                ex.getMessage()
        );
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex) {
        log.error("Непредвиденная ошибка сервера (500): ", ex);

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "SYS_500",
                "Произошла внутренняя ошибка сервера. Обратитесь к администратору."
        );
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(WarehouseLockedException.class)
    public ResponseEntity<ErrorResponse> handleWarehouseLocked(WarehouseLockedException ex) {
        log.warn("Операция отклонена: склад заблокирован — {}", ex.getMessage());
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(), HttpStatus.CONFLICT.value(), "WHS_001", ex.getMessage());
        return new ResponseEntity<>(response, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(org.springframework.security.authorization.AuthorizationDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AuthorizationDeniedException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.FORBIDDEN.value(),
                "AUTH_403",
                "У вас недостаточно прав для выполнения этой операции."
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleServiceAccessDeniedException(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(
                LocalDateTime.now(), HttpStatus.FORBIDDEN.value(), "AUTH_403",
                "У вас недостаточно прав для выполнения этой операции."));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockingFailure(ObjectOptimisticLockingFailureException ex) {
        ErrorResponse error = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "CONFLICT_LOCK",
                "Данные были изменены другим пользователем или процессом. Пожалуйста, обновите страницу и попробуйте снова."
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }
}
