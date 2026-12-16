package ru.mirea.relogo.belov.dto;

import jakarta.validation.constraints.*;

public record NoteRequest(
    @NotBlank @Size(max = 4000) String text, boolean pinned, @PositiveOrZero Long version) {}
