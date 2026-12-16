package ru.mirea.relogo.belov.domain;

import jakarta.persistence.*;
import lombok.*;
import ru.mirea.relogo.common.BaseEntity;

@Entity
@Table(name = "order_notes")
@Getter
@Setter
@NoArgsConstructor
public class OrderNote extends BaseEntity {
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "order_id", nullable = false)
  private MovingOrderModel order;

  @Column(nullable = false, length = 150)
  private String author;

  @Column(nullable = false, length = 4000)
  private String text;

  @Column(nullable = false)
  private boolean pinned;
}
