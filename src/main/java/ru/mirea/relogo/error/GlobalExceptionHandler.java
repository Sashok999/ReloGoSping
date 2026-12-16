package ru.mirea.relogo.error;

import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.*;
import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private ResponseEntity<ApiError> error(
      HttpStatus status, String text, Map<String, String> fields) {
    return ResponseEntity.status(status)
        .body(new ApiError(Instant.now(), status.value(), text, MDC.get("correlationId"), fields));
  }

  @ExceptionHandler(ApiException.class)
  ResponseEntity<ApiError> domain(ApiException e) {
    return error(e.status, e.getMessage(), Map.of());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
    Map<String, String> fields = new LinkedHashMap<>();
    e.getBindingResult()
        .getFieldErrors()
        .forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
    return error(HttpStatus.BAD_REQUEST, "Проверьте поля запроса", fields);
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    ConstraintViolationException.class,
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
    MaxUploadSizeExceededException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class,
    org.springframework.web.HttpMediaTypeNotSupportedException.class,
    org.springframework.web.bind.MissingServletRequestParameterException.class,
    org.springframework.validation.BindException.class
  })
  ResponseEntity<ApiError> bad(Exception e) {
    return error(HttpStatus.BAD_REQUEST, "Неверные параметры или формат данных", Map.of());
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  ResponseEntity<ApiError> notFound(Exception e) {
    return error(HttpStatus.NOT_FOUND, "Ресурс не найден", Map.of());
  }

  @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
  ResponseEntity<ApiError> method(Exception e) {
    return error(HttpStatus.METHOD_NOT_ALLOWED, "Метод не поддерживается", Map.of());
  }

  @ExceptionHandler({
    OptimisticLockingFailureException.class,
    jakarta.persistence.OptimisticLockException.class
  })
  ResponseEntity<ApiError> stale(Exception e) {
    return error(HttpStatus.CONFLICT, "Запись уже изменена. Обновите данные", Map.of());
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<ApiError> integrity(Exception e) {
    return error(
        HttpStatus.CONFLICT,
        "Нарушено ограничение данных: номер занят или запись используется",
        Map.of());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> unexpected(Exception e) {
    log.error("Unhandled error, correlationId={}", MDC.get("correlationId"), e);
    return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", Map.of());
  }
}
