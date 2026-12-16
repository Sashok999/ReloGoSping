package ru.mirea.relogo.belov.filter;

import jakarta.persistence.criteria.Predicate;
import java.util.*;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.relogo.belov.domain.MovingOrderModel;
import ru.mirea.relogo.error.ApiException;

public final class OrderSpecification {
  private OrderSpecification() {}

  public static String escape(String s) {
    return s.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }

  public static Specification<MovingOrderModel> of(OrderFilter f) {
    if (f.getQ() != null && f.getQ().length() > 200)
      throw ApiException.bad("Поисковая строка слишком длинная");
    if (f.getMass() != null && f.getMassOp() == null) throw ApiException.bad("Укажите сравнение массы");
    return (root, query, cb) -> {
      List<Predicate> p = new ArrayList<>();
      if (f.getArchived() != null) p.add(cb.equal(root.get("archived"), f.getArchived()));
      if (f.getClientId() != null) p.add(cb.equal(root.get("client").get("id"), f.getClientId()));
      if (f.getForemanId() != null)
        p.add(cb.equal(root.get("foreman").get("id"), f.getForemanId()));
      if (f.getStatus() != null) p.add(cb.equal(root.get("status"), f.getStatus()));
      if (f.getFragile() != null) p.add(cb.equal(root.get("fragile"), f.getFragile()));
      if (f.getComplexity() != null) p.add(cb.equal(root.get("complexity"), f.getComplexity()));
      if (f.getTag() != null && !f.getTag().isBlank())
        p.add(cb.isMember(f.getTag().trim().toLowerCase(Locale.ROOT), root.get("tags")));
      if (f.getMass() != null) {
        var x = root.<Integer>get("mass");
        int m = f.getMass();
        p.add(
            switch (f.getMassOp()) {
              case EQ -> cb.equal(x, m);
              case NE -> cb.notEqual(x, m);
              case GT -> cb.greaterThan(x, m);
              case GE -> cb.greaterThanOrEqualTo(x, m);
              case LT -> cb.lessThan(x, m);
              case LE -> cb.lessThanOrEqualTo(x, m);
            });
      }
      if (f.getQ() != null && !f.getQ().isBlank()) {
        String s = "%" + escape(f.getQ().trim()) + "%";
        p.add(
            cb.or(
                cb.like(cb.lower(root.get("orderNumber")), s, '\\'),
                cb.like(cb.lower(root.get("startAddress")), s, '\\'),
                cb.like(cb.lower(root.get("endAddress")), s, '\\'),
                cb.like(cb.lower(root.get("description")), s, '\\'),
                cb.like(cb.lower(root.get("client").get("name")), s, '\\')));
      }
      return cb.and(p.toArray(Predicate[]::new));
    };
  }
}
