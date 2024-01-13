package org.roaringbitmap.bithacking;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.roaringbitmap.BitmapContainer;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 6, timeUnit = TimeUnit.MILLISECONDS, time = 500)
@Measurement(iterations = 10, timeUnit = TimeUnit.MILLISECONDS, time = 500)
@BenchmarkMode(Mode.Throughput)
@State(Scope.Benchmark)
@Fork(value = 1, jvmArgsAppend = {"--enable-preview",
})
public class XorBitCountSeparateLoopBenchmark {
  public long[] array1;
  public long[] array2;
  public long[] array3;
  private final static int n = BitmapContainer.MAX_CAPACITY / Long.SIZE;

  @Setup
  public void setUp() {
    array1 = fillArray(n);
    array2 = fillArray(n);
    array3 = fillArray(n);
  }

  private static long[] fillArray(int n) {
    long[] array = new long[n];
    Random r = new Random(1234);
    for (int i = 0; i < n; i++) {
      array[i] = r.nextLong();
    }
    return array;
  }

  @Benchmark
  public void together(Blackhole blackhole) {
    blackhole.consume(together(array1, array2, array3));
    blackhole.consume(array3);
  }


  @Benchmark
  public void separated(Blackhole blackhole) {
    blackhole.consume(separated(array1, array2, array3));
    blackhole.consume(array3);
  }

  @Benchmark
  public void separatedSameArray(Blackhole blackhole) {
    blackhole.consume(separatedSameArray(array2, array3));
    blackhole.consume(array3);
  }

  @Benchmark
  public void separatedEightAtOnce(Blackhole blackhole) {
    blackhole.consume(separatedEightAtOnce(array1, array2, array3));
    blackhole.consume(array3);
  }

  private static long together(long[] array1, long[] array2, long[] array3) {
    long result = 0;
    for (int i = 0; i < array1.length; i++) {
      long value = array1[i] ^ array2[i];
      array3[i] = value;
      result += Long.bitCount(value);
    }
    return result;
  }

  private static long separated(long[] array1, long[] array2, long[] array3) {
    long result = 0;
    for (int i = 0; i < array1.length; i++) {
      array3[i] = array1[i] ^ array2[i];
    }
    for (int i = 0; i < array1.length; i++) {
      result += Long.bitCount(array1[i] ^ array2[i]);
    }
    return result;
  }

  private static long separatedSameArray(long[] array2, long[] array3) {
    long result = 0;
    for (int i = 0; i < array2.length; i++) {
      array3[i] = array2[i] ^ array3[i];
    }
    for (int i = 0; i < array2.length; i++) {
      result += Long.bitCount(array2[i] ^ array3[i]);
    }
    return result;
  }

  private static long separatedEightAtOnce(long[] array1, long[] array2, long[] array3) {
    long result = 0;
    for (int i = 0; i < array1.length; i++) {
      array3[i] = array1[i] ^ array2[i];
    }
    for (int i = 0; i < array1.length - 7; i += 8) {
      result += (Long.bitCount(array1[i] ^ array2[i]))
          + (Long.bitCount(array1[i + 1] ^ array2[i + 1]))
          + (Long.bitCount(array1[i + 2] ^ array2[i + 2]))
          + (Long.bitCount(array1[i + 3] ^ array2[i + 3]))
          + (Long.bitCount(array1[i + 4] ^ array2[i + 4]))
          + (Long.bitCount(array1[i + 5] ^ array2[i + 5]))
          + (Long.bitCount(array1[i + 6] ^ array2[i + 6]))
          + (Long.bitCount(array1[i + 7] ^ array2[i + 7]));
    }
    return result;
  }
}