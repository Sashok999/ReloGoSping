package ru.mirea.relogo.belov.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import ru.mirea.relogo.belov.domain.MovingOrderStatus;

public record BulkRequest(
    @NotNull Action action,
    @NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items,
    MovingOrderStatus status,
    @Size(max = 40) String tag) {
  public enum Action {
    ARCHIVE,
    RESTORE,
    STATUS,
    ADD_TAG,
    REMOVE_TAG
  }

  public record Item(@NotNull UUID id, @NotNull @PositiveOrZero Long version) {}
}
