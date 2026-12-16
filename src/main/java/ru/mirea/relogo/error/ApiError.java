package ru.mirea.relogo.error;

import java.time.Instant;
import java.util.Map;

public record ApiError(
    Instant timestamp,
    int status,
    String message,
    String correlationId,
    Map<String, String> errors) {}
