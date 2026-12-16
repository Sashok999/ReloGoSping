package ru.mirea.relogo.abdykalykov.domain;

import jakarta.persistence.*;
import lombok.*;
import ru.mirea.relogo.common.BaseEntity;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee extends BaseEntity {
  @Column(nullable = false, length = 150)
  private String fullName;

  @Column(nullable = false, length = 30)
  private String phone;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private EmployeeRole role;

  @Column(nullable = false)
  private int salary;

  @Column(nullable = false)
  private boolean enabled = true;
}
