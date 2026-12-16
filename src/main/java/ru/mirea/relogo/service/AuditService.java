package ru.mirea.relogo.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import ru.mirea.relogo.common.*;
import ru.mirea.relogo.domain.AuditEvent;
import ru.mirea.relogo.dto.AuditResponse;
import ru.mirea.relogo.belov.filter.OrderSpecification;
import ru.mirea.relogo.repository.AuditRepository;
import ru.mirea.relogo.security.CurrentUser;

@Service
@RequiredArgsConstructor
public class AuditService {
  private final AuditRepository repository;

  @Transactional
  public void record(String type, String entity, UUID id, String description) {
    var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
    recordAs(auth == null ? "system" : CurrentUser.get().username(), type, entity, id, description);
  }

  @Transactional
  public void recordAs(String actor, String type, String entity, UUID id, String description) {
    AuditEvent e = new AuditEvent();
    e.setActor(actor);
    e.setEventType(type);
    e.setEntityType(entity);
    e.setEntityId(id);
    e.setDescription(description);
    e.setCorrelationId(MDC.get("correlationId") == null ? "system" : MDC.get("correlationId"));
    repository.save(e);
  }

  @Transactional(readOnly = true)
  public PageResponse<AuditResponse> list(String q, int page, int size, String sort) {
    if (q.length() > 200)
      throw ru.mirea.relogo.error.ApiException.bad("Поисковая строка слишком длинная");
    String like = "%" + OrderSpecification.escape(q) + "%";
    Specification<AuditEvent> spec =
        (r, s, cb) ->
            cb.or(
                cb.like(cb.lower(r.get("actor")), like, '\\'),
                cb.like(cb.lower(r.get("eventType")), like, '\\'),
                cb.like(cb.lower(r.get("description")), like, '\\'),
                cb.like(cb.lower(r.get("correlationId")), like, '\\'));
    return PageResponse.from(
        repository
            .findAll(
                spec,
                Paging.of(
                    page, size, sort, Set.of("occurredAt", "actor", "eventType", "entityType")))
            .map(AuditResponse::from));
  }
}
