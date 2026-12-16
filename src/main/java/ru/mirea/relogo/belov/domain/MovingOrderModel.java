package ru.mirea.relogo.belov.domain;

import jakarta.persistence.*;
import java.util.*;
import lombok.*;
import ru.mirea.relogo.abdykalykov.domain.Employee;
import ru.mirea.relogo.common.BaseEntity;
import ru.mirea.relogo.gall.domain.Client;

@Entity
@Table(name = "moving_orders")
@Getter
@Setter
@NoArgsConstructor
public class MovingOrderModel extends BaseEntity {
  @Column(nullable = false, unique = true, length = 64)
  private String orderNumber;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "client_id", nullable = false)
  private Client client;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "foreman_id", nullable = false)
  private Employee foreman;

  @Column(nullable = false, length = 500)
  private String startAddress;

  @Column(nullable = false, length = 500)
  private String endAddress;

  @Column(nullable = false, length = 2000)
  private String description = "";

  @Column(nullable = false)
  private int mass;

  @Column(nullable = false)
  private boolean fragile;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private MovingOrderStatus status = MovingOrderStatus.IN_PROCESSING;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private MovingComplexity complexity = MovingComplexity.LOW;

  @Column(nullable = false)
  private boolean archived;

  @ElementCollection
  @CollectionTable(name = "moving_order_tag", joinColumns = @JoinColumn(name = "order_id"))
  @Column(name = "tag", nullable = false, length = 40)
  private Set<String> tags = new LinkedHashSet<>();
}
