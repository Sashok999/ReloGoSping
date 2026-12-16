package ru.mirea.relogo.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "refresh_sessions")
@Getter
@Setter
public class RefreshSession {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;
  @Version private long version;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id")
  private UserAccount user;
  private String tokenHash;
  private Instant expiresAt;
  private boolean revoked;
}
