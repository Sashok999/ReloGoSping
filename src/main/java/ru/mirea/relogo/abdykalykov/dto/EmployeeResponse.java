package ru.mirea.relogo.abdykalykov.dto;

import java.util.UUID;
import ru.mirea.relogo.abdykalykov.domain.Employee;
import ru.mirea.relogo.abdykalykov.domain.EmployeeRole;

public record EmployeeResponse(
    UUID id,
    String fullName,
    String phone,
    EmployeeRole role,
    int salary,
    boolean enabled,
    long version) {
  public static EmployeeResponse from(Employee e) {
    return new EmployeeResponse(
        e.getId(),
        e.getFullName(),
        e.getPhone(),
        e.getRole(),
        e.getSalary(),
        e.isEnabled(),
        e.getVersion());
  }
}
