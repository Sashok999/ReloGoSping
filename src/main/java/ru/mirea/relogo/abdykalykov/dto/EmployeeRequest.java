package ru.mirea.relogo.abdykalykov.dto;

import jakarta.validation.constraints.*;
import ru.mirea.relogo.abdykalykov.domain.EmployeeRole;

public record EmployeeRequest(
    @NotBlank @Size(max = 150) String fullName,
    @NotBlank @Pattern(regexp = "[+0-9() -]{5,30}") String phone,
    @NotNull EmployeeRole role,
    @Min(0) @Max(10000000) int salary,
    boolean enabled,
    @PositiveOrZero Long version) {}
