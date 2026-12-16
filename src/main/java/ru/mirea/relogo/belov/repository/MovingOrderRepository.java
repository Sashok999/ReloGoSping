package ru.mirea.relogo.belov.repository;

import java.util.*;
import org.springframework.data.jpa.repository.*;
import ru.mirea.relogo.belov.domain.MovingOrderModel;

public interface MovingOrderRepository
    extends JpaRepository<MovingOrderModel, UUID>, JpaSpecificationExecutor<MovingOrderModel> {
  Optional<MovingOrderModel> findByOrderNumber(String number);

  boolean existsByOrderNumber(String number);
}
