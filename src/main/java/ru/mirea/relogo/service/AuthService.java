package ru.mirea.relogo.service;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.domain.*;
import ru.mirea.relogo.dto.AccountDto.*;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.repository.*;
import ru.mirea.relogo.security.*;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
  private final UserRepository users;
  private final SessionRepository sessions;
  private final Passwords passwords;
  private final JwtService jwt;
  private final AuditService audit;
  private final SecureRandom random = new SecureRandom();

  @Value("${ACCESS_TOKEN_MINUTES:15}")
  private int minutes;
  @Value("${REFRESH_TOKEN_DAYS:14}")
  private int days;

  // При ошибке входа сохраняем счётчик попыток и запись аудита.
  @Transactional(noRollbackFor = ApiException.class)
  public Tokens login(Login request) {
    String email = request.username().toLowerCase(Locale.ROOT);
    var user = users.findByEmail(email).orElse(null);
    Instant now = Instant.now();
    if (user == null || !user.isActive()
        || user.getLockedUntil() != null && user.getLockedUntil().isAfter(now))
      throw denied();
    if (!passwords.matches(request.password(), user.getPasswordHash())) {
      user.setFailedAttempts(user.getFailedAttempts() + 1);
      if (user.getFailedAttempts() >= 5) {
        user.setLockedUntil(now.plusSeconds(900));
        user.setFailedAttempts(0);
      }
      audit.recordAs(email, "LOGIN_FAILED", "USER", user.getId(), "Ошибка входа");
      throw denied();
    }
    user.setFailedAttempts(0);
    user.setLockedUntil(null);
    var session = new RefreshSession();
    session.setUser(user);
    session.setExpiresAt(now.plus(days, ChronoUnit.DAYS));
    audit.recordAs(email, "LOGIN", "USER", user.getId(), "Вход в систему");
    return issue(session);
  }

  public Tokens refresh(Refresh request) {
    var session = sessions.findByTokenHash(hash(request.refreshToken())).orElseThrow(this::denied);
    if (!valid(session)) throw denied();
    return issue(session);
  }

  public void logout(Refresh request) {
    var session = sessions.findByTokenHash(hash(request.refreshToken())).orElseThrow(this::denied);
    if (!valid(session)) throw denied();
    session.setRevoked(true);
    var user = session.getUser();
    audit.recordAs(user.getEmail(), "LOGOUT", "USER", user.getId(), "Выход из системы");
  }

  @Transactional(readOnly = true)
  public Optional<Profile> authenticate(String token) {
    var claims = jwt.verify(token);
    UUID id = UUID.fromString(claims.get("sid", String.class));
    return sessions.findById(id).filter(this::valid).map(RefreshSession::getUser)
        .filter(user -> user.getId().toString().equals(claims.getSubject()))
        .map(Profile::from);
  }

  private boolean valid(RefreshSession session) {
    return !session.isRevoked() && session.getExpiresAt().isAfter(Instant.now())
        && session.getUser().isActive();
  }

  private Tokens issue(RefreshSession session) {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    session.setTokenHash(hash(refresh));
    sessions.saveAndFlush(session);
    Instant expires = Instant.now().truncatedTo(ChronoUnit.SECONDS).plus(minutes, ChronoUnit.MINUTES);
    var user = session.getUser();
    String access = jwt.issue(user.getId(), session.getId(), expires);
    return new Tokens(access, "Bearer", expires, refresh, user.isMustChangePassword());
  }

  private String hash(String token) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private ApiException denied() {
    return new ApiException(HttpStatus.UNAUTHORIZED, "Неверные данные входа или сессия недействительна");
  }
}
