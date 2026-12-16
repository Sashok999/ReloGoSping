package ru.mirea.relogo.belov.service;

import ru.mirea.relogo.belov.domain.MovingComplexity;

public final class ComplexityCalculator {
  private ComplexityCalculator() {}

  public static MovingComplexity calculate(int mass, boolean fragile) {
    if (mass > 1000) return MovingComplexity.HIGH;
    if (mass > 300 || fragile) return MovingComplexity.MEDIUM;
    return MovingComplexity.LOW;
  }
}
