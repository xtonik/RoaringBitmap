package org.roaringbitmap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TinyOptimizationTest {

  private final static int NUMBER_LIMIT = 100_000;
  @Test
  public void testShiftByNumberMod8() {
    for (int i = 0; i < NUMBER_LIMIT; i++) {
      assertEquals(shiftByNumberMod8Original(i), shiftByNumberMod8Replaced(i));
    }
  }
  public static int shiftByNumberMod8Original(int i) { return 1 << (i % 8); }
  public static int shiftByNumberMod8Replaced(int i) { return 1 << (i & 7); }

  @Test
  public void joinConstants1() {
    for (int i = 0; i < NUMBER_LIMIT; i++) {
      assertEquals(joinConstantsOriginal1(i), joinConstantsReplaced1(i));
    }
  }

  @Test
  public void joinConstants2() {
    for (int i = 0; i < NUMBER_LIMIT; i++) {
      assertEquals(joinConstantsOriginal2(i), joinConstantsReplaced2(i));
    }
  }

  public static int joinConstantsOriginal1(int size) {
    return 4 + (size + 7) / 8 + 4 * size;
  }

  public static int joinConstantsReplaced1(int size) {
    return (33 * size + 7 + 32) / 8;
  }

  public static int joinConstantsOriginal2(int size) {
    return 4 + (size + 7) / 8 + 8 * size;
  }

  public static int joinConstantsReplaced2(int size) {
    return (65 * size + 7 + 32) / 8;
  }
}
