package ru.mirea.relogo.gall.dto;

import jakarta.validation.constraints.*;

public record ClientRequest(
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Pattern(regexp = "[+0-9() -]{5,30}") String phone,
    @Email @Size(max = 254) String email,
    boolean enabled,
    @PositiveOrZero Long version) {}
