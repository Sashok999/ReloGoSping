package ru.mirea.relogo.belov.repository;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.relogo.belov.domain.OrderNote;

public interface OrderNoteRepository extends JpaRepository<OrderNote, UUID> {
  List<OrderNote> findByOrderIdOrderByPinnedDescCreatedAtDesc(UUID id);

  void deleteByOrderId(UUID id);
}
