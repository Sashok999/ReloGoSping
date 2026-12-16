package ru.mirea.relogo.belov.filter;

import java.util.UUID;
import lombok.Data;
import ru.mirea.relogo.belov.domain.*;

@Data
public class OrderFilter {
  private String q;
  private UUID clientId;
  private UUID foremanId;
  private MovingOrderStatus status;
  private Boolean fragile;
  private MovingComplexity complexity;
  private String tag;
  private Boolean archived = false;
  private Integer mass;
  private Comparison massOp = Comparison.GE;

  public enum Comparison {
    EQ,
    NE,
    GT,
    GE,
    LT,
    LE
  }
}
