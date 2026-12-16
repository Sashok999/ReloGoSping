package ru.mirea.relogo.belov.service;

import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.abdykalykov.domain.EmployeeRole;
import ru.mirea.relogo.abdykalykov.repository.EmployeeRepository;
import ru.mirea.relogo.belov.domain.*;
import ru.mirea.relogo.belov.domain.MovingOrderModel;
import ru.mirea.relogo.belov.dto.*;
import ru.mirea.relogo.belov.filter.*;
import ru.mirea.relogo.belov.repository.*;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.gall.repository.ClientRepository;
import ru.mirea.relogo.service.AuditService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovingOrderService {
  private final MovingOrderRepository orders;
  private final ClientRepository clients;
  private final EmployeeRepository employees;
  private final OrderNoteRepository notes;
  private final AuditService audit;

  public Page<OrderResponse> list(OrderFilter filter, Pageable page) {
    return orders.findAll(OrderSpecification.of(filter), page).map(OrderResponse::from);
  }

  public OrderResponse get(UUID id) {
    return OrderResponse.from(require(id));
  }

  public MovingOrderModel require(UUID id) {
    return orders.findById(id).orElseThrow(() -> ApiException.missing("Заказ не найден"));
  }

  public void validateReferences(OrderRequest r, MovingOrderModel old) {
    var c = clients.findById(r.clientId()).orElseThrow(() -> ApiException.bad("Клиент не найден"));
    var e =
        employees.findById(r.foremanId()).orElseThrow(() -> ApiException.bad("Бригадир не найден"));
    if (!c.isEnabled() && (old == null || !old.getClient().getId().equals(c.getId())))
      throw ApiException.bad("Клиент отключён");
    if ((!e.isEnabled() || e.getRole() != EmployeeRole.FOREMAN)
        && (old == null || !old.getForeman().getId().equals(e.getId())))
      throw ApiException.bad("Выберите активного сотрудника с должностью FOREMAN");
    if (r.startAddress().trim().equalsIgnoreCase(r.endAddress().trim()))
      throw ApiException.bad("Адреса отправления и назначения должны различаться");
  }

  @Transactional
  public OrderResponse create(OrderRequest r) {
    if (orders.existsByOrderNumber(r.orderNumber()))
      throw ApiException.conflict("Номер заказа уже занят");
    validateReferences(r, null);
    var o = new MovingOrderModel();
    apply(o, r);
    orders.saveAndFlush(o);
    audit.record("CREATE", "ORDER", o.getId(), "Создан заказ " + o.getOrderNumber());
    return OrderResponse.from(o);
  }

  @Transactional
  public OrderResponse update(UUID id, OrderRequest r) {
    var o = require(id);
    checkVersion(o, r.version());
    validateReferences(r, o);
    orders
        .findByOrderNumber(r.orderNumber())
        .filter(x -> !x.getId().equals(id))
        .ifPresent(
            x -> {
              throw ApiException.conflict("Номер заказа уже занят");
            });
    apply(o, r);
    orders.flush();
    audit.record("UPDATE", "ORDER", id, "Изменён заказ " + o.getOrderNumber());
    return OrderResponse.from(o);
  }

  @Transactional
  public OrderResponse archive(UUID id, long version, boolean value) {
    var o = require(id);
    checkVersion(o, version);
    o.setArchived(value);
    orders.flush();
    audit.record(value ? "ARCHIVE" : "RESTORE", "ORDER", id, o.getOrderNumber());
    return OrderResponse.from(o);
  }

  @Transactional
  public void permanentDelete(UUID id, long version) {
    var o = require(id);
    checkVersion(o, version);
    if (!o.isArchived()) throw ApiException.bad("Сначала архивируйте заказ");
    notes.deleteByOrderId(id);
    orders.delete(o);
    orders.flush();
    audit.record("DELETE", "ORDER", id, o.getOrderNumber());
  }

  @Transactional
  public OrderResponse bulkChange(
      UUID id, long version, String action, MovingOrderStatus status, String tag) {
    var o = require(id);
    checkVersion(o, version);
    switch (action) {
      case "ARCHIVE" -> o.setArchived(true);
      case "RESTORE" -> o.setArchived(false);
      case "STATUS" -> {
        if (status == null) throw ApiException.bad("Не указан статус");
        o.setStatus(status);
      }
      case "ADD_TAG" -> {
        o.getTags().add(normalizeTag(tag));
        if (o.getTags().size() > 20) throw ApiException.bad("Не более 20 тегов");
      }
      case "REMOVE_TAG" -> o.getTags().remove(normalizeTag(tag));
      default -> throw ApiException.bad("Неизвестная операция");
    }
    orders.flush();
    audit.record("BULK_" + action, "ORDER", id, o.getOrderNumber());
    return OrderResponse.from(o);
  }

  public static void checkVersion(MovingOrderModel o, Long version) {
    if (version == null) throw ApiException.bad("Укажите version");
    if (o.getVersion() != version)
      throw ApiException.conflict("Заказ уже изменён. Обновите карточку");
  }

  private void apply(MovingOrderModel o, OrderRequest r) {
    o.setOrderNumber(r.orderNumber());
    o.setClient(clients.getReferenceById(r.clientId()));
    o.setForeman(employees.getReferenceById(r.foremanId()));
    o.setStartAddress(r.startAddress().trim());
    o.setEndAddress(r.endAddress().trim());
    o.setDescription(r.description().trim());
    o.setMass(r.mass());
    o.setFragile(r.fragile());
    o.setStatus(r.status());
    o.setComplexity(ComplexityCalculator.calculate(r.mass(), r.fragile()));
    o.getTags().clear();
    r.tags().forEach(t -> o.getTags().add(normalizeTag(t)));
  }

  private String normalizeTag(String t) {
    if (t == null
        || t.isBlank()
        || t.trim().length() > 40
        || t.contains("|")
        || t.contains("\n")
        || t.contains("\r"))
      throw ApiException.bad("Тег: 1–40 символов, без вертикальной черты и переносов строк");
    return t.trim().toLowerCase(Locale.ROOT);
  }
}
