package ru.mirea.relogo.belov.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mirea.relogo.belov.dto.*;
import ru.mirea.relogo.error.ApiException;

@Service
@RequiredArgsConstructor
public class BulkService {
  private final MovingOrderService service;
  private final PlatformTransactionManager tx;

  public record Result(UUID id, boolean success, String message) {}

  public List<Result> apply(BulkRequest request) {
    Set<UUID> seen = new HashSet<>();
    List<Result> result = new ArrayList<>();
    for (var item : request.items()) {
      if (!seen.add(item.id())) {
        result.add(new Result(item.id(), false, "Повтор UUID в запросе"));
        continue;
      }
      try {
        new TransactionTemplate(tx)
            .executeWithoutResult(
                s ->
                    service.bulkChange(
                        item.id(),
                        item.version(),
                        request.action().name(),
                        request.status(),
                        request.tag()));
        result.add(new Result(item.id(), true, "OK"));
      } catch (ApiException e) {
        result.add(new Result(item.id(), false, e.getMessage()));
      } catch (OptimisticLockingFailureException e) {
        result.add(new Result(item.id(), false, "Конфликт версии"));
      }
    }
    return result;
  }
}
