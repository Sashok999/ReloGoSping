package ru.mirea.relogo.dto;

import java.time.Instant;
import java.util.UUID;
import ru.mirea.relogo.domain.AuditEvent;

public record AuditResponse(
    UUID id,
    Instant occurredAt,
    String actor,
    String eventType,
    String entityType,
    UUID entityId,
    String description,
    String correlationId) {
  public static AuditResponse from(AuditEvent e) {
    return new AuditResponse(
        e.getId(),
        e.getOccurredAt(),
        e.getActor(),
        e.getEventType(),
        e.getEntityType(),
        e.getEntityId(),
        e.getDescription(),
        e.getCorrelationId());
  }
}
