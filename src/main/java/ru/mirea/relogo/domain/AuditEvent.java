package ru.mirea.relogo.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "audit_events")
@Getter
@Setter
@NoArgsConstructor
public class AuditEvent {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private Instant occurredAt = Instant.now();

  @Column(nullable = false, length = 254)
  private String actor;

  @Column(nullable = false, length = 50)
  private String eventType;

  @Column(nullable = false, length = 50)
  private String entityType;

  private UUID entityId;

  @Column(nullable = false, length = 500)
  private String description;

  @Column(nullable = false, length = 64)
  private String correlationId;
}
