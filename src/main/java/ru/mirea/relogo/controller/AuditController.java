package ru.mirea.relogo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.common.PageResponse;
import ru.mirea.relogo.dto.AuditResponse;
import ru.mirea.relogo.service.AuditService;

@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
public class AuditController {
  private final AuditService service;

  @GetMapping
  public PageResponse<AuditResponse> list(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "occurredAt,desc") String sort) {
    return service.list(q, page, size, sort);
  }
}
