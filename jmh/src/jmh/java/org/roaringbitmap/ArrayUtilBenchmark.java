package org.roaringbitmap;

import org.openjdk.jmh.annotations.*;
import org.roaringbitmap.ArrayUtil;

import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
public class ArrayUtilBenchmark {
  long[] array;
  @Param({"10000"})
  public int zeroes;

  @Setup(Level.Iteration)
  public void setup() {
    array = new long[10000];
    ArrayUtil.allocateZeroes(zeroes);
  }

  @Benchmark
  public long[] resetBits() {
    //ArrayUtil.resetBits(array, 10, 1000);
    System.arraycopy(ArrayUtil.ZEROES, 0, array, 10, 1000);
    return array;
  }

  @Benchmark
  public long[] resetArray() {
    for (int j = 0; j < 1000; j++) {
      array[j + 10] = 0L;
    }
    return array;
  }
}
