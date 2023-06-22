package org.roaringbitmap.tiny;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

import static java.lang.Long.numberOfTrailingZeros;

@Fork(value = 1, jvmArgsPrepend = {"--illegal-access=warn"})
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
public class BitwiseOrVsPlusBenchmark {

    public int i = 100;
    public int j = 3000000;

    @Benchmark
    public void plus(Blackhole blackhole) {
        blackhole.consume(plus(i, j));
    }

    @Benchmark
    public void bitwiseOr(Blackhole blackhole) {
        blackhole.consume(bitwiseOr(i, j));
    }

    @Benchmark
    public void bitwiseOrAndShift(Blackhole blackhole) {
        blackhole.consume(bitwiseOrAndShift(i, j));
    }

    public int plus(int i, int j) {
        return i * 64 + numberOfTrailingZeros(j);
    }

    public int bitwiseOr(int i, int j) {
        return i * 64 | numberOfTrailingZeros(j);
    }

    public int bitwiseOrAndShift(int i, int j) {
        return (i << 6) | numberOfTrailingZeros(j);
    }

    @Benchmark
    public void plus64(Blackhole blackhole) {
        blackhole.consume(plus64(i << 6, i * 500));
    }

    @Benchmark
    public void bitwiseOr64(Blackhole blackhole) {
        blackhole.consume(bitwiseOr64(i << 6, i * 500));
    }

    public int plus64(int i, int j) {
        return i + numberOfTrailingZeros(j);
    }

    public int bitwiseOr64(int i, int j) {
        return i | numberOfTrailingZeros(j);
    }

    @Benchmark
    public void inBrackets(Blackhole blackhole) {
        blackhole.consume(inBrackets(i));
    }

    @Benchmark
    public void outOfBrackets(Blackhole blackhole) {
        blackhole.consume(outOfBrackets(i));
    }

    public int inBrackets(int i) { return (i + 1) * 64; }

    public int outOfBrackets(int i) { return 64 + i * 64; }
}