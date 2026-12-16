package ru.mirea.relogo.belov.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.belov.service.AnalyticsService;

@RestController
@RequiredArgsConstructor
public class AnalyticsController {
  private final AnalyticsService service;

  @GetMapping("/api/analytics/summary")
  public AnalyticsService.Summary summary() {
    return service.summary();
  }
}
