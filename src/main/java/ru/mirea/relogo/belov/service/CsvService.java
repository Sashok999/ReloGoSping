package ru.mirea.relogo.belov.service;

import jakarta.validation.Validator;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.*;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.relogo.belov.domain.MovingOrderStatus;
import ru.mirea.relogo.belov.dto.*;
import ru.mirea.relogo.belov.filter.*;
import ru.mirea.relogo.belov.repository.MovingOrderRepository;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.security.CurrentUser;
import ru.mirea.relogo.service.AuditService;

@Service
@RequiredArgsConstructor
public class CsvService {
  private static final String[] HEADERS = {
    "orderNumber",
    "clientId",
    "foremanId",
    "startAddress",
    "endAddress",
    "description",
    "mass",
    "fragile",
    "status",
    "tags",
    "version"
  };
  private final MovingOrderRepository repository;
  private final MovingOrderService orders;
  private final Validator validator;
  private final PlatformTransactionManager tx;
  private final AuditService audit;
  private final Map<UUID, Job> jobs = new ConcurrentHashMap<>();

  public enum Mode {
    ONLY_NEW,
    UPSERT
  }

  public record RowResult(long row, String orderNumber, boolean success, String message) {}

  public record Preview(
      UUID previewId, int validRows, int invalidRows, List<RowResult> rows, Instant expiresAt) {}

  public record Applied(int successful, int failed, List<RowResult> rows) {}

  private record Row(long line, OrderRequest request) {}

  private record Job(UUID owner, Mode mode, List<Row> valid, List<RowResult> errors, Instant expiresAt) {}

  @Transactional(readOnly = true)
  public Preview preview(MultipartFile file, Mode mode) {
    if (file.isEmpty() || file.getSize() > 2 * 1024 * 1024)
      throw ApiException.bad("CSV должен быть от 1 байта до 2 МБ");
    jobs.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(Instant.now()));
    if (jobs.size() >= 20)
      throw ApiException.bad("Слишком много ожидающих импортов; подождите 10 минут");
    List<Row> valid = new ArrayList<>();
    List<RowResult> result = new ArrayList<>();
    List<RowResult> errors = new ArrayList<>();
    Set<String> numbers = new HashSet<>();
    try {
      String content = new String(file.getBytes(), StandardCharsets.UTF_8);
      if (content.startsWith("\ufeff")) content = content.substring(1);
      try (CSVParser parser =
          CSVFormat.DEFAULT
              .builder()
              .setHeader()
              .setSkipHeaderRecord(true)
              .setIgnoreEmptyLines(true)
              .setAllowMissingColumnNames(false)
              .get()
              .parse(new StringReader(content))) {
        if (!parser.getHeaderMap().keySet().containsAll(Arrays.asList(HEADERS)))
          throw ApiException.bad("Нужны колонки: " + String.join(",", HEADERS));
        for (CSVRecord record : parser) {
          if (result.size() >= 5000) throw ApiException.bad("Не более 5000 строк за импорт");
          long line = record.getRecordNumber() + 1;
          String number = "";
          try {
            number = cell(record, "orderNumber");
            if (!numbers.add(number)) throw ApiException.bad("Повтор номера в CSV");
            String flag = cell(record, "fragile");
            if (!flag.equals("true") && !flag.equals("false"))
              throw ApiException.bad("fragile: только true или false");
            String tags = cell(record, "tags");
            String version = cell(record, "version");
            OrderRequest request =
                new OrderRequest(
                    number,
                    UUID.fromString(cell(record, "clientId")),
                    UUID.fromString(cell(record, "foremanId")),
                    cell(record, "startAddress"),
                    cell(record, "endAddress"),
                    cell(record, "description"),
                    Integer.parseInt(cell(record, "mass")),
                    Boolean.parseBoolean(flag),
                    MovingOrderStatus.valueOf(cell(record, "status")),
                    tags.isBlank()
                        ? Set.of()
                        : new LinkedHashSet<>(Arrays.asList(tags.split("\\|"))),
                    version.isBlank() ? null : Long.valueOf(version));
            var violations = validator.validate(request);
            if (!violations.isEmpty())
              throw ApiException.bad(
                  violations.stream()
                      .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                      .sorted()
                      .collect(java.util.stream.Collectors.joining("; ")));
            var existing = repository.findByOrderNumber(number).orElse(null);
            if (existing != null && mode == Mode.ONLY_NEW)
              throw ApiException.conflict("Номер уже существует");
            if (existing != null) MovingOrderService.checkVersion(existing, request.version());
            orders.validateReferences(request, existing);
            valid.add(new Row(line, request));
            result.add(
                new RowResult(
                    line, number, true, existing == null ? "Будет создан" : "Будет обновлён"));
          } catch (ApiException | IllegalArgumentException e) {
            String message =
                e instanceof ApiException
                    ? e.getMessage()
                    : "Неверный UUID, число, статус или формат строки";
            var error = new RowResult(line, number, false, message);
            result.add(error);
            errors.add(error);
          }
        }
      }
    } catch (IOException | UncheckedIOException e) {
      throw ApiException.bad(
          "Не удалось прочитать CSV: проверьте UTF-8, разделитель запятую и кавычки");
    }
    UUID id = UUID.randomUUID();
    Instant expiry = Instant.now().plusSeconds(600);
    jobs.put(id, new Job(CurrentUser.id(), mode, List.copyOf(valid), List.copyOf(errors), expiry));
    return new Preview(id, valid.size(), errors.size(), result, expiry);
  }

  public Applied apply(UUID previewId) {
    Job job = jobs.get(previewId);
    if (job == null || !job.owner().equals(CurrentUser.id()) || job.expiresAt().isBefore(Instant.now()))
      throw ApiException.bad("Проверка импорта истекла или уже применена");
    if (!jobs.remove(previewId, job)) throw ApiException.conflict("Импорт уже применяется");
    List<RowResult> result = new ArrayList<>(job.errors());
    int ok = 0;
    for (Row row : job.valid()) {
      try {
        new TransactionTemplate(tx)
            .executeWithoutResult(
                s -> {
                  var existing =
                      repository.findByOrderNumber(row.request().orderNumber()).orElse(null);
                  if (existing != null) {
                    if (job.mode() == Mode.ONLY_NEW)
                      throw ApiException.conflict("Номер уже существует");
                    orders.update(existing.getId(), row.request());
                  } else orders.create(row.request());
                });
        ok++;
        result.add(new RowResult(row.line(), row.request().orderNumber(), true, "Применено"));
      } catch (ApiException e) {
        result.add(new RowResult(row.line(), row.request().orderNumber(), false, e.getMessage()));
      } catch (DataAccessException e) {
        result.add(
            new RowResult(
                row.line(), row.request().orderNumber(), false, "Конфликт данных или версии"));
      }
    }
    audit.record("IMPORT", "ORDER", null, "Успешно: " + ok + ", ошибок: " + (result.size() - ok));
    result.sort(Comparator.comparingLong(RowResult::row));
    return new Applied(ok, result.size() - ok, result);
  }

  @Transactional(readOnly = true)
  public byte[] export(OrderFilter filter) {
    try (StringWriter out = new StringWriter();
        CSVPrinter csv =
            new CSVPrinter(out, CSVFormat.DEFAULT.builder().setHeader(HEADERS).get())) {
      int page = 0;
      org.springframework.data.domain.Page<ru.mirea.relogo.belov.domain.MovingOrderModel> chunk;
      do {
        chunk =
            repository.findAll(
                OrderSpecification.of(filter),
                PageRequest.of(page++, 200, Sort.by("orderNumber").and(Sort.by("id"))));
        for (var o : chunk)
          csv.printRecord(
              safe(o.getOrderNumber()),
              o.getClient().getId(),
              o.getForeman().getId(),
              safe(o.getStartAddress()),
              safe(o.getEndAddress()),
              safe(o.getDescription()),
              o.getMass(),
              o.isFragile(),
              o.getStatus(),
              safe(String.join("|", new TreeSet<>(o.getTags()))),
              o.getVersion());
      } while (chunk.hasNext());
      csv.flush();
      return ("\ufeff" + out).getBytes(StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String safe(String s) {
    return !s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 ? "'" + s : s;
  }

  private static String cell(CSVRecord r, String key) {
    String s = r.get(key);
    if (s.length() > 1 && s.charAt(0) == '\'' && "=+-@\t\r".indexOf(s.charAt(1)) >= 0)
      s = s.substring(1);
    return s;
  }
}
