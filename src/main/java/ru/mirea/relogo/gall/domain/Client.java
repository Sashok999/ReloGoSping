package ru.mirea.relogo.gall.domain;

import jakarta.persistence.*;
import lombok.*;
import ru.mirea.relogo.common.BaseEntity;

@Entity
@Table(name = "clients")
@Getter
@Setter
@NoArgsConstructor
public class Client extends BaseEntity {
  @Column(nullable = false, length = 150)
  private String name;

  @Column(nullable = false, length = 30)
  private String phone;

  @Column(length = 254)
  private String email;

  @Column(nullable = false)
  private boolean enabled = true;
}
