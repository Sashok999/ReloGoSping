package ru.mirea.relogo.gall.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.gall.domain.Client;
import ru.mirea.relogo.gall.dto.*;
import ru.mirea.relogo.gall.repository.ClientRepository;
import ru.mirea.relogo.service.AuditService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientService {
  private final ClientRepository repository;
  private final AuditService audit;

  public List<ClientResponse> list() {
    return repository.findAll(org.springframework.data.domain.Sort.by("name")).stream()
        .map(ClientResponse::from)
        .toList();
  }

  @Transactional
  public ClientResponse save(UUID id, ClientRequest r) {
    Client c =
        id == null
            ? new Client()
            : repository.findById(id).orElseThrow(() -> ApiException.missing("Клиент не найден"));
    if (id != null && (r.version() == null || r.version() != c.getVersion()))
      throw ApiException.conflict("Клиент уже изменён");
    c.setName(r.name().trim());
    c.setPhone(r.phone().trim());
    c.setEmail(r.email() == null ? null : r.email().trim());
    c.setEnabled(r.enabled());
    repository.saveAndFlush(c);
    audit.record(id == null ? "CREATE" : "UPDATE", "CLIENT", c.getId(), c.getName());
    return ClientResponse.from(c);
  }
}
