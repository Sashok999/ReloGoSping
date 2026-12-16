package ru.mirea.relogo.abdykalykov.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.abdykalykov.domain.Employee;

public interface EmployeeRepository
    extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {}
