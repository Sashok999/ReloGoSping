package ru.mirea.relogo.belov.dto;

import jakarta.validation.constraints.*;
import java.util.*;
import ru.mirea.relogo.belov.domain.MovingOrderStatus;

public record OrderRequest(
    @NotBlank @Pattern(regexp = "[A-Za-z0-9А-Яа-яЁё._/-]{1,64}") String orderNumber,
    @NotNull UUID clientId,
    @NotNull UUID foremanId,
    @NotBlank @Size(max = 500) String startAddress,
    @NotBlank @Size(max = 500) String endAddress,
    @NotNull @Size(max = 2000) String description,
    @Min(1) @Max(100000) int mass,
    boolean fragile,
    @NotNull MovingOrderStatus status,
    @NotNull @Size(max = 20) Set<@NotBlank @Size(max = 40) @Pattern(regexp = "[^|\\r\\n]+") String> tags,
    @PositiveOrZero Long version) {}
