package ru.mirea.relogo.belov.controller;

import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.belov.dto.NoteRequest;
import ru.mirea.relogo.belov.service.NoteService;

@RestController
@RequestMapping("/api/orders/{orderId}/notes")
@RequiredArgsConstructor
public class NoteController {
  private final NoteService service;

  @GetMapping
  public List<NoteService.NoteView> list(@PathVariable UUID orderId) {
    return service.list(orderId);
  }

  @PostMapping
  public NoteService.NoteView create(
      @PathVariable UUID orderId, @Valid @RequestBody NoteRequest r) {
    return service.create(orderId, r);
  }

  @PutMapping("/{noteId}")
  public NoteService.NoteView update(
      @PathVariable UUID orderId, @PathVariable UUID noteId, @Valid @RequestBody NoteRequest r) {
    return service.update(orderId, noteId, r);
  }

  @DeleteMapping("/{noteId}")
  public void delete(
      @PathVariable UUID orderId, @PathVariable UUID noteId, @RequestParam long version) {
    service.delete(orderId, noteId, version);
  }
}
