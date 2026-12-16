package ru.mirea.relogo.gall.controller;

import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.mirea.relogo.gall.dto.*;
import ru.mirea.relogo.gall.service.ClientService;

@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {
  private final ClientService service;

  @GetMapping
  public List<ClientResponse> list() {
    return service.list();
  }

  @PostMapping
  public ClientResponse create(@Valid @RequestBody ClientRequest r) {
    return service.save(null, r);
  }

  @PutMapping("/{id}")
  public ClientResponse update(@PathVariable UUID id, @Valid @RequestBody ClientRequest r) {
    return service.save(id, r);
  }
}
