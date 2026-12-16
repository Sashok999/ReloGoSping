package ru.mirea.relogo.abdykalykov.controller;

import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.abdykalykov.dto.*;
import ru.mirea.relogo.abdykalykov.service.EmployeeService;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {
  private final EmployeeService service;

  @GetMapping
  public List<EmployeeResponse> list() {
    return service.list();
  }

  @PostMapping
  public EmployeeResponse create(@Valid @RequestBody EmployeeRequest r) {
    return service.save(null, r);
  }

  @PutMapping("/{id}")
  public EmployeeResponse update(@PathVariable UUID id, @Valid @RequestBody EmployeeRequest r) {
    return service.save(id, r);
  }
}
