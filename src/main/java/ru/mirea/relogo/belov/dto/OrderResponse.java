package ru.mirea.relogo.belov.dto;

import java.time.Instant;
import java.util.*;
import ru.mirea.relogo.belov.domain.*;
import ru.mirea.relogo.belov.domain.MovingOrderModel;

public record OrderResponse(
    UUID id,
    String orderNumber,
    UUID clientId,
    String clientName,
    UUID foremanId,
    String foremanName,
    String startAddress,
    String endAddress,
    String description,
    int mass,
    boolean fragile,
    MovingOrderStatus status,
    MovingComplexity complexity,
    Set<String> tags,
    boolean archived,
    long version,
    Instant createdAt,
    Instant updatedAt) {
  public static OrderResponse from(MovingOrderModel o) {
    return new OrderResponse(
        o.getId(),
        o.getOrderNumber(),
        o.getClient().getId(),
        o.getClient().getName(),
        o.getForeman().getId(),
        o.getForeman().getFullName(),
        o.getStartAddress(),
        o.getEndAddress(),
        o.getDescription(),
        o.getMass(),
        o.isFragile(),
        o.getStatus(),
        o.getComplexity(),
        new TreeSet<>(o.getTags()),
        o.isArchived(),
        o.getVersion(),
        o.getCreatedAt(),
        o.getUpdatedAt());
  }
}
