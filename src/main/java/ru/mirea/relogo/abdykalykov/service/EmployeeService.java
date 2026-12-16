package ru.mirea.relogo.abdykalykov.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.abdykalykov.domain.Employee;
import ru.mirea.relogo.abdykalykov.dto.*;
import ru.mirea.relogo.abdykalykov.repository.EmployeeRepository;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.service.AuditService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {
  private final EmployeeRepository repository;
  private final AuditService audit;

  public List<EmployeeResponse> list() {
    return repository.findAll(org.springframework.data.domain.Sort.by("fullName")).stream()
        .map(EmployeeResponse::from)
        .toList();
  }

  @Transactional
  public EmployeeResponse save(UUID id, EmployeeRequest r) {
    Employee e =
        id == null
            ? new Employee()
            : repository
                .findById(id)
                .orElseThrow(() -> ApiException.missing("Сотрудник не найден"));
    if (id != null && (r.version() == null || r.version() != e.getVersion()))
      throw ApiException.conflict("Сотрудник уже изменён");
    e.setFullName(r.fullName().trim());
    e.setPhone(r.phone().trim());
    e.setRole(r.role());
    e.setSalary(r.salary());
    e.setEnabled(r.enabled());
    repository.saveAndFlush(e);
    audit.record(id == null ? "CREATE" : "UPDATE", "EMPLOYEE", e.getId(), e.getFullName());
    return EmployeeResponse.from(e);
  }
}
