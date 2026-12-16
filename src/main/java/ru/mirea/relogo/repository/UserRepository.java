package ru.mirea.relogo.repository;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.domain.UserAccount;

public interface UserRepository extends JpaRepository<UserAccount, UUID> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<UserAccount> findByEmail(String email);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<UserAccount> findLockedById(UUID id);
}
