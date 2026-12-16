package ru.mirea.relogo.security;

import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.mirea.relogo.dto.AccountDto.Profile;

public final class CurrentUser {
  private CurrentUser() {}

  public static Profile get() {
    return (Profile) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
  }

  public static UUID id() {
    return get().id();
  }
}
