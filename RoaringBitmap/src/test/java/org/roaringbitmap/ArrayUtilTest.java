package org.roaringbitmap;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class ArrayUtilTest {

  public static long[] a = new long[10_000];
  public static char[] b = new char[10_000];

  static {
    // TODO more test cases for different sizes of pre-allocated array
    ArrayUtil.allocateNaturals(1 << 16 - 1);
  }

  @MethodSource("rangesConstant")
  @ParameterizedTest(name = "setBits from {0}, length {1}")
  public void setBits(int start, int len) {
    Arrays.fill(a, 0L);
    ArrayUtil.setBits(a, start, len);
    verifyConstantFill(a, start, len, 0L, ~0L);
  }

  @MethodSource("rangesConstant")
  @ParameterizedTest(name = "resetBits from {0}, length {1}")
  public void resetBits(int start, int len) {
    Arrays.fill(a, ~0L);
    ArrayUtil.resetBits(a, start, len);
    verifyConstantFill(a, start, len, ~0L, 0L);
  }

  @MethodSource("rangesNaturals")
  @ParameterizedTest(name = "copyNaturals at {0} from {1}, length {2}")
  public void copyNaturals(int pos, int from, int len) {
    Arrays.fill(b, (char) ~0);
    int to = from + len;
    ArrayUtil.copyNaturals(b, pos, from, to);
    verifyNaturalFill(b, pos, from, to);
  }

  private static void verifyNaturalFill(char[] a, int pos, int from, int to) {
    for (int i = 0; i < a.length; i++) {
      int expected = pos <= i && i < pos + to - from ? i - pos + from : ~0;
      assertEquals(expected, a[i], "for element at " + i);
    }
  }

  private static void verifyConstantFill(long[] a, int from, int len, long before, long after) {
    for (int i = 0; i < a.length; i++) {
      int expected = (int) (from <= i && i < from + len ? after : before);
      assertEquals(expected, a[i], "for element at " + i);
    }
  }

  private static Stream<Arguments> rangesConstant() {
    List<Arguments> values = new ArrayList<>();
    for (int start = 0; start < 5000; start += 1000) {
      for (int len = 10; len <= 1000; len *= 10) {
        values.add(Arguments.of(start, len));
      }
    }
    return values.stream();
  }

  private static Stream<Arguments> rangesNaturals() {
    List<Arguments> values = new ArrayList<>();
    for (int pos = 0; pos < 5000; pos += 1000) {
      for (int start = 0; start < 5000; start += 1000) {
        for (int len = 10; len <= 1000; len *= 10) {
          values.add(Arguments.of(pos, start, len));
        }
      }
    }
    return values.stream();
  }
}