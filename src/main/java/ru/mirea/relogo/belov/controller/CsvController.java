package ru.mirea.relogo.belov.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.relogo.belov.filter.OrderFilter;
import ru.mirea.relogo.belov.service.CsvService;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class CsvController {
  private final CsvService service;

  public record Apply(@NotNull UUID previewId) {}

  @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public CsvService.Preview preview(
      @RequestParam MultipartFile file,
      @RequestParam(defaultValue = "ONLY_NEW") CsvService.Mode mode) {
    return service.preview(file, mode);
  }

  @PostMapping("/import/apply")
  public CsvService.Applied apply(@Valid @RequestBody Apply r) {
    return service.apply(r.previewId());
  }

  @GetMapping("/export")
  public ResponseEntity<byte[]> export(@org.springdoc.core.annotations.ParameterObject @ModelAttribute OrderFilter filter) {
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=orders.csv")
        .body(service.export(filter));
  }
}
