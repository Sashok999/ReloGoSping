package ru.mirea.relogo.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.common.*;
import ru.mirea.relogo.domain.*;
import ru.mirea.relogo.dto.AccountDto.*;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.repository.*;
import ru.mirea.relogo.security.*;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
  private final UserRepository users;
  private final SessionRepository sessions;
  private final Passwords passwords;
  private final AuditService audit;

  public void bootstrap(String email, String password) {
    if (users.count() == 0)
      create(new CreateUser(email, "Администратор", Set.of(Role.ADMIN), password));
  }

  @Transactional(readOnly = true)
  public PageResponse<Profile> list(int page, int size) {
    var paging = Paging.of(page, size, "email", Set.of("email"));
    return PageResponse.from(users.findAll(paging).map(Profile::from));
  }

  public Profile create(CreateUser request) {
    var user = new UserAccount();
    user.setActive(true);
    user.setEmail(request.username().toLowerCase(Locale.ROOT));
    user.setName(request.name().trim());
    user.getRoles().addAll(request.roles());
    setPassword(user, request.temporaryPassword(), true);
    users.saveAndFlush(user);
    audit.record("CREATE", "USER", user.getId(), "Создан пользователь");
    return Profile.from(user);
  }

  public Profile update(UUID id, UpdateUser request) {
    var user = require(id);
    if (user.getVersion() != request.version()) throw ApiException.conflict("Пользователь изменён");
    if (id.equals(CurrentUser.id()) && (!request.active() || !request.roles().contains(Role.ADMIN)))
      throw ApiException.bad("Нельзя отключить свой аккаунт или снять с себя роль администратора");
    user.setEmail(request.username().toLowerCase(Locale.ROOT));
    user.setName(request.name().trim());
    user.setActive(request.active());
    user.getRoles().clear();
    user.getRoles().addAll(request.roles());
    users.flush();
    sessions.revokeAll(id);
    audit.record("UPDATE", "USER", id, "Изменена учётная запись");
    return Profile.from(user);
  }

  public void reset(UUID id, ResetPassword request) {
    setPassword(require(id), request.temporaryPassword(), true);
    sessions.revokeAll(id);
    audit.record("PASSWORD_RESET", "USER", id, "Установлен временный пароль");
  }

  public void change(ChangePassword request) {
    var user = require(CurrentUser.id());
    if (!passwords.matches(request.currentPassword(), user.getPasswordHash()))
      throw ApiException.bad("Текущий пароль неверен");
    setPassword(user, request.newPassword(), false);
    sessions.revokeAll(user.getId());
    audit.record("PASSWORD_CHANGE", "USER", user.getId(), "Пароль изменён");
  }

  private void setPassword(UserAccount user, String value, boolean temporary) {
    if (user.getPasswordHash() != null && passwords.matches(value, user.getPasswordHash()))
      throw ApiException.bad("Новый пароль должен отличаться от текущего");
    user.setPasswordHash(passwords.hash(value));
    user.setMustChangePassword(temporary);
    user.setLockedUntil(null);
    user.setFailedAttempts(0);
  }

  private UserAccount require(UUID id) {
    return users.findLockedById(id).orElseThrow(() -> ApiException.missing("Пользователь не найден"));
  }
}
