package ru.mirea.relogo.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.domain.RefreshSession;

public interface SessionRepository extends JpaRepository<RefreshSession, UUID> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<RefreshSession> findByTokenHash(String tokenHash);

  @Modifying
  @Query("update RefreshSession s set s.revoked=true, s.version=s.version+1 where s.user.id=:id and s.revoked=false")
  void revokeAll(UUID id);
}
