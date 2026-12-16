package ru.mirea.relogo.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.domain.AuditEvent;

public interface AuditRepository
    extends JpaRepository<AuditEvent, UUID>, JpaSpecificationExecutor<AuditEvent> {}
