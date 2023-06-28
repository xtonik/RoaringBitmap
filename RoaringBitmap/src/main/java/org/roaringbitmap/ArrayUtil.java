package org.roaringbitmap;

import java.util.Arrays;

public class ArrayUtil {
    private static final int USE_ARRAYCOPY_FOR_FILL_MIN_SIZE = 7; // determined empirically via benchmarking
    private static final int ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT = 1024; // ~ 8kB TODO what about pre-allocate more by default?
    private static final int ALL_BITS_SET = ~0;
    private static final int ALL_BITS_UNSET = 0;
    private static long[] ZEROES, ONES;

    static {
        allocateOnes(ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT);
        allocateZeroes(ALLOCATED_ARRAY_FOR_FILL_SIZE_DEFAULT);
    }

    public static void allocateOnes(int size) {
        ONES = new long[size];
        Arrays.fill(ONES, ALL_BITS_SET);
    }

    public static void allocateZeroes(int size) {
        ZEROES = new long[size];
        // Arrays.fill(ZEROES, ALL_BITS_UNSET); // unnecessary in java
    }

    public static void setBits(long[] array) {
        setBits(array, 0, array.length);
    }

    public static void setBits(long[] array, int offset, int len) {
        long[] ones = ONES; // grab reference first to be thread-safe when re-allocating
        if (len >= USE_ARRAYCOPY_FOR_FILL_MIN_SIZE && len <= ones.length) {
            System.arraycopy(ones, 0, array, offset, len);
        } else {
            for (int j = offset; j < len; ++j) {
                array[j] = ALL_BITS_SET;
            }
        }
    }

    public static void resetBits(long[] array) {
        resetBits(array, 0, array.length);
    }

    public static void resetBits(long[] array, int offset, int len) {
        long[] zeroes = ZEROES; // grab reference first to be thread-safe when re-allocating
        if (len >= USE_ARRAYCOPY_FOR_FILL_MIN_SIZE && len <= zeroes.length) {
            System.arraycopy(zeroes, 0, array, offset, len);
        } else {
            for (int j = offset; j < len; ++j) {
                array[j] = ALL_BITS_UNSET;
            }
        }
    }

    /**
     * Private constructor to prevent instantiation of utility class
     */
    private ArrayUtil() {

    }
}