package org.roaringbitmap.bithacking;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.runner.RunnerException;

import java.util.Random;
import java.util.concurrent.TimeUnit;
@State(Scope.Benchmark)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 6, timeUnit = TimeUnit.MILLISECONDS, time = 200)
@Measurement(iterations = 10, timeUnit = TimeUnit.MILLISECONDS, time = 200)
public class BitCountBenchmark {
    public long[] array;
    final static int n = 10000;
    @Setup
    public void setUp() {
        array = fillArray(n);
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
    public void one(Blackhole blackhole) {
        blackhole.consume(oneAtOnce(array));
    }

    @Benchmark
    public void two(Blackhole blackhole) {
        blackhole.consume(twoAtOnce(array));
    }
    @Benchmark
    public void four(Blackhole blackhole) {
        blackhole.consume(fourAtOnce(array));
    }
    private static long twoAtOnce(long[] array) {
        long result = 0;
        for (int i = 0; i < array.length; i+=2) {
            result += Long.bitCount(array[i]) + Long.bitCount(array[i + 1]);
        }
        return result;
    }

    private static long fourAtOnce(long[] array) {
        long result = 0;
        for (int i = 0; i < array.length; i+=4) {
            result += Long.bitCount(array[i]) + Long.bitCount(array[i + 1])
            + Long.bitCount(array[i+2]) + Long.bitCount(array[i + 3]);
        }
        return result;
    }

    private static long oneAtOnce(long[] array) {
        long result = 0;
        for (int i = 0; i < array.length; i++) {
            result += Long.bitCount(array[i]);
        }
        return result;
    }

    public static void main(String[] args) {
        System.out.println(oneAtOnce(fillArray(n)));
        System.out.println(twoAtOnce(fillArray(n)));
        System.out.println(fourAtOnce(fillArray(n)));
    }
}
