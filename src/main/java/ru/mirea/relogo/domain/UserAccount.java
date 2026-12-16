package ru.mirea.relogo.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import lombok.*;
import ru.mirea.relogo.common.BaseEntity;

@Entity
@Table(name = "user_accounts")
@Getter
@Setter
public class UserAccount extends BaseEntity {
  @Column(nullable = false, unique = true, length = 254)
  private String email;
  private String name;
  private String passwordHash;
  private boolean active;
  private boolean mustChangePassword;
  private int failedAttempts;
  private Instant lockedUntil;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
  @Enumerated(EnumType.STRING)
  @Column(name = "role")
  private Set<Role> roles = new HashSet<>();
}
