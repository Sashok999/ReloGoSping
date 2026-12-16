package ru.mirea.relogo.common;

import java.util.Set;
import org.springframework.data.domain.*;
import ru.mirea.relogo.error.ApiException;

public final class Paging {
  private Paging() {}

  public static Pageable of(int page, int size, String sort, Set<String> allowed) {
    if (page < 0 || size < 1 || size > 100)
      throw ApiException.bad("Страница должна быть >=0, размер от 1 до 100");
    String[] parts = sort.split(",", -1);
    if (parts.length > 2 || !allowed.contains(parts[0]))
      throw ApiException.bad("Недопустимое поле сортировки");
    Sort.Direction direction =
        parts.length == 2 ? Sort.Direction.fromString(parts[1]) : Sort.Direction.ASC;
    return PageRequest.of(page, size, Sort.by(direction, parts[0]).and(Sort.by("id")));
  }
}
