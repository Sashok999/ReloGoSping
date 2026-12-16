package ru.mirea.relogo.belov;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import ru.mirea.relogo.belov.domain.MovingComplexity;
import ru.mirea.relogo.belov.service.ComplexityCalculator;

class BusinessRulesTest {
  @Test
  void complexityBoundaries() {
    assertEquals(MovingComplexity.LOW, ComplexityCalculator.calculate(300, false));
    assertEquals(MovingComplexity.MEDIUM, ComplexityCalculator.calculate(301, false));
    assertEquals(MovingComplexity.MEDIUM, ComplexityCalculator.calculate(1, true));
    assertEquals(MovingComplexity.MEDIUM, ComplexityCalculator.calculate(1000, false));
    assertEquals(MovingComplexity.HIGH, ComplexityCalculator.calculate(1001, false));
  }
}
