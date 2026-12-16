package ru.mirea.relogo.belov.controller;

import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.belov.dto.*;
import ru.mirea.relogo.belov.filter.OrderFilter;
import ru.mirea.relogo.belov.service.*;
import ru.mirea.relogo.common.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class MovingOrderController {
  private final MovingOrderService service;
  private final BulkService bulk;

  @GetMapping
  public PageResponse<OrderResponse> list(
      @org.springdoc.core.annotations.ParameterObject @ModelAttribute OrderFilter filter,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "createdAt,desc") String sort) {
    return PageResponse.from(
        service.list(
            filter,
            Paging.of(
                page,
                size,
                sort,
                Set.of("createdAt", "updatedAt", "orderNumber", "mass", "status", "complexity"))));
  }

  @GetMapping("/{id}")
  public OrderResponse get(@PathVariable UUID id) {
    return service.get(id);
  }

  @PostMapping
  public OrderResponse create(@Valid @RequestBody OrderRequest r) {
    return service.create(r);
  }

  @PutMapping("/{id}")
  public OrderResponse update(@PathVariable UUID id, @Valid @RequestBody OrderRequest r) {
    return service.update(id, r);
  }

  @DeleteMapping("/{id}")
  public OrderResponse archive(@PathVariable UUID id, @RequestParam long version) {
    return service.archive(id, version, true);
  }

  @PostMapping("/{id}/restore")
  public OrderResponse restore(@PathVariable UUID id, @RequestParam long version) {
    return service.archive(id, version, false);
  }

  @DeleteMapping("/{id}/permanent")
  public void delete(@PathVariable UUID id, @RequestParam long version) {
    service.permanentDelete(id, version);
  }

  @PostMapping("/bulk")
  public List<BulkService.Result> bulk(@Valid @RequestBody BulkRequest r) {
    return bulk.apply(r);
  }
}
