package ru.mirea.relogo.belov.service;

import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.relogo.belov.domain.OrderNote;
import ru.mirea.relogo.belov.dto.NoteRequest;
import ru.mirea.relogo.belov.repository.OrderNoteRepository;
import ru.mirea.relogo.error.ApiException;
import ru.mirea.relogo.security.CurrentUser;
import ru.mirea.relogo.service.AuditService;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoteService {
  private final OrderNoteRepository notes;
  private final MovingOrderService orders;
  private final AuditService audit;

  public record NoteView(
      UUID id,
      String author,
      String text,
      boolean pinned,
      long version,
      Instant createdAt,
      Instant updatedAt) {
    static NoteView from(OrderNote n) {
      return new NoteView(
          n.getId(),
          n.getAuthor(),
          n.getText(),
          n.isPinned(),
          n.getVersion(),
          n.getCreatedAt(),
          n.getUpdatedAt());
    }
  }

  public List<NoteView> list(UUID orderId) {
    orders.require(orderId);
    return notes.findByOrderIdOrderByPinnedDescCreatedAtDesc(orderId).stream()
        .map(NoteView::from)
        .toList();
  }

  @Transactional
  public NoteView create(UUID orderId, NoteRequest r) {
    var n = new OrderNote();
    n.setOrder(orders.require(orderId));
    n.setAuthor(CurrentUser.get().name());
    n.setText(r.text().trim());
    n.setPinned(r.pinned());
    notes.saveAndFlush(n);
    audit.record("NOTE_CREATE", "ORDER", orderId, "Добавлена заметка");
    return NoteView.from(n);
  }

  @Transactional
  public NoteView update(UUID orderId, UUID noteId, NoteRequest r) {
    var n = require(orderId, noteId);
    if (r.version() == null || r.version() != n.getVersion())
      throw ApiException.conflict("Заметка уже изменена");
    n.setText(r.text().trim());
    n.setPinned(r.pinned());
    notes.flush();
    audit.record("NOTE_UPDATE", "ORDER", orderId, "Изменена заметка");
    return NoteView.from(n);
  }

  @Transactional
  public void delete(UUID orderId, UUID noteId, long version) {
    var n = require(orderId, noteId);
    if (n.getVersion() != version) throw ApiException.conflict("Заметка уже изменена");
    notes.delete(n);
    audit.record("NOTE_DELETE", "ORDER", orderId, "Удалена заметка");
  }

  private OrderNote require(UUID orderId, UUID noteId) {
    var n = notes.findById(noteId).orElseThrow(() -> ApiException.missing("Заметка не найдена"));
    if (!n.getOrder().getId().equals(orderId)) throw ApiException.missing("Заметка не найдена");
    return n;
  }
}
