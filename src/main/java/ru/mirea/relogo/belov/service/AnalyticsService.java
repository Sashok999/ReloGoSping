package ru.mirea.relogo.belov.service;

import jakarta.persistence.EntityManager;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {
  private final EntityManager em;

  public record Bucket(String key, String label, long count) {}

  public record Summary(
      long total,
      long active,
      long archived,
      long fragile,
      double averageMass,
      List<Bucket> byClient,
      List<Bucket> byStatus,
      List<Bucket> byComplexity) {}

  public Summary summary() {
    Object[] totals =
        em.createQuery(
                "select count(o),sum(case when o.archived=false then 1 else 0 end),sum(case when"
                    + " o.archived=true then 1 else 0 end),sum(case when o.fragile=true then 1 else"
                    + " 0 end),avg(o.mass) from MovingOrderModel o",
                Object[].class)
            .getSingleResult();
    List<Bucket> clients =
        em
            .createQuery(
                "select o.client.id,o.client.name,count(o) from MovingOrderModel o group by"
                    + " o.client.id,o.client.name order by o.client.name",
                Object[].class)
            .getResultList()
            .stream()
            .map(r -> new Bucket(r[0].toString(), r[1].toString(), n(r[2])))
            .toList();
    return new Summary(
        n(totals[0]),
        n(totals[1]),
        n(totals[2]),
        n(totals[3]),
        totals[4] == null ? 0 : ((Number) totals[4]).doubleValue(),
        clients,
        group("status"),
        group("complexity"));
  }

  private List<Bucket> group(String field) {
    // Only the two fixed internal field names above reach this query.
    return em
        .createQuery(
            "select o."
                + field
                + ",count(o) from MovingOrderModel o group by o."
                + field
                + " order by o."
                + field,
            Object[].class)
        .getResultList()
        .stream()
        .map(r -> new Bucket(r[0].toString(), r[0].toString(), n(r[1])))
        .toList();
  }

  private static long n(Object o) {
    return o == null ? 0 : ((Number) o).longValue();
  }
}
