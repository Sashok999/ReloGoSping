package ru.mirea.relogo.security;

import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import ru.mirea.relogo.error.ApiException;

@Component
public class Passwords {
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

  public String hash(String value) {
    if (value.length() < 8 || value.getBytes(StandardCharsets.UTF_8).length > 72
        || value.chars().noneMatch(Character::isLetter)
        || value.chars().noneMatch(Character::isDigit))
      throw ApiException.bad("Пароль должен содержать буквы и цифры, минимум 8 символов, максимум 72 байта");
    return encoder.encode(value);
  }

  public boolean matches(String value, String hash) {
    return value.getBytes(StandardCharsets.UTF_8).length <= 72 && encoder.matches(value, hash);
  }
}
