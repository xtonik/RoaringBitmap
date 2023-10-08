package org.roaringbitmap;

import java.util.Arrays;

public class ArrayUtil {
  private static final int USE_ARRAYCOPY_MIN_SIZE = 7; // determined empirically via benchmarking

  // TODO what about pre-allocate more by default?
  private static final int ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT = 1024; // ~ 8kB
  private static final int ALLOCATED_ARRAY_FOR_CHAR_FILL_SIZE_DEFAULT = 1024; // ~ 8kB
  private static final int ALL_BITS_SET = ~0;
  private static final int ALL_BITS_UNSET = 0;

  private static final char ALL_BITS_CHAR_UNSET = (char)0;

  private static final int RECOMMENDED_NATURALS_MAX = 1 << 16;
  static long[] ZEROES;
  private static long[] ONES;

  private static char[] ZEROES_AS_CHAR;
  private static char[] NATURALS; // natural number series preceded by zero

  static {
    allocateOnes(ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT);
    allocateZeroes(ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT);
    allocateZeroesAsChar(ALLOCATED_ARRAY_FOR_CHAR_FILL_SIZE_DEFAULT);
    allocateNaturals(RECOMMENDED_NATURALS_MAX);
  }

  /** Allocates optimal length of constant array for filling array by natural numbers.
   *
  */
  public static void allocateNaturalsOptimal() {
    allocateNaturals(RECOMMENDED_NATURALS_MAX);
  }

  /** Allocates optimal length of constant array for filling array by natural numbers.
   *
   */
  public static void allocateNaturals(int to) {
    if (to > RECOMMENDED_NATURALS_MAX) {
      throw new IllegalArgumentException("values can be up to 2^16, not " + to);
    }
    if (to < 0) {
      NATURALS = new char[0];
    } else {
      NATURALS = new char[to + 1];
      fillNaturals(NATURALS, 0, 0, to + 1);
    }
  }

  public static void allocateOnes(int size) {
    ONES = new long[size];
    Arrays.fill(ONES, ALL_BITS_SET);
  }

  public static void allocateZeroes(int size) {
    ZEROES = new long[size];
    // Arrays.fill(ZEROES, ALL_BITS_UNSET); // unnecessary in java
  }

  public static void allocateZeroesAsChar(int size) {
    ZEROES_AS_CHAR = new char[size];
    //Arrays.fill(ZEROES_AS_CHAR, ALL_BITS_CHAR_UNSET); // unnecessary in java
  }

  public static void setBits(long[] array) {
    setBits(array, 0, array.length);
  }

  public static void setBits(long[] array, int offset, int len) {
    fill(array, offset, len, true);
  }

  public static void resetBits(long[] array) {
    resetBits(array, 0, array.length);
  }

  public static void resetBits(long[] array, int offset, int len) {
    fill(array, offset, len, false);
  }

  public static void resetBits(char[] array, int offset, int len) {
    fill(array, offset, len);
  }

  private static void fill(char[] array, int offset, int len) {
    int rest = len;
    if (len >= USE_ARRAYCOPY_MIN_SIZE) {
      char[] zeroesAsChar = ZEROES_AS_CHAR; // local copy to be thread-safe
      int numberOfWholeCopies = zeroesAsChar.length == 0 ? 0 : len / zeroesAsChar.length;
      for (int i = 0; i < numberOfWholeCopies; i++) {
        System.arraycopy(zeroesAsChar, 0, array, offset, zeroesAsChar.length);
        rest -= zeroesAsChar.length;
        offset += zeroesAsChar.length;
      }
      if (rest > 0 && zeroesAsChar.length >= rest) {
        System.arraycopy(zeroesAsChar, 0, array, offset, rest);
        rest = 0; // to skip iterating loop below
      }
    }
    for (int j = 0; j < rest; j++) {
      array[j + offset] = ALL_BITS_CHAR_UNSET;
    }
  }

  private static void fill(long[] array, int offset, int len, boolean set) {
    int rest = len;
    if (len >= USE_ARRAYCOPY_MIN_SIZE) {
      long[] bits = set ? ONES : ZEROES; // local copy to be thread-safe
      int numberOfWholeCopies = bits.length == 0 ? 0 : len / bits.length;
      for (int i = 0; i < numberOfWholeCopies; i++) {
        System.arraycopy(bits, 0, array, offset, bits.length);
        offset += bits.length;
        rest -= bits.length;
      }
      if (rest > 0 && bits.length >= rest) {
        System.arraycopy(bits, 0, array, offset, rest);
        rest = 0; // to skip iterating loop below
      }
    }
    int shortBits = set ? ALL_BITS_SET : ALL_BITS_UNSET;
    for (int j = 0; j < rest; j++) {
      array[j + offset] = shortBits;
    }
  }

  /**
   * Private constructor to prevent instantiation of utility class
   */
  private ArrayUtil() {

  }

  private static void fillNaturals(char[] a, int pos, int from, int to) {
    for (int i = 0; i < to - from; i++) {
      a[pos + i] = (char) (from + i);
    }
  }

  /** Copy natural numbers to array.
   *
   * @param a destination char array
   * @param pos start position in destination array
   * @param from first natural number, inclusive
   * @param to last natural number, exclusive
  */
  public static void copyNaturals(char[] a, int pos, int from, int to) {
    final char[] naturals = NATURALS;// grab reference first to be thread-safe
    if (USE_ARRAYCOPY_MIN_SIZE < a.length && to < naturals.length) {
      System.arraycopy(naturals, from, a, pos, to - from);
    } else {
      fillNaturals(a, pos, from, to);
    }
  }
}