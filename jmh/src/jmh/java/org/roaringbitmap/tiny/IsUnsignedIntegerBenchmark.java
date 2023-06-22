package org.roaringbitmap.tiny;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@Fork(value = 1, jvmArgsPrepend = {"--illegal-access=warn"})
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
public class IsUnsignedIntegerBenchmark {

    @Param({"1", "40"})
    public int shift;
    public long i;

    @Setup(Level.Invocation)
    public void prepare() {
        i = 1L << shift;
    }

    @Benchmark
    public void twoConditions(Blackhole blackhole) {
        blackhole.consume(twoConditions(i));
    }

    @Benchmark
    public void shift(Blackhole blackhole) {
        blackhole.consume(shift(i));
    }

    @Benchmark
    public void and(Blackhole blackhole) {
        blackhole.consume(and(i));
    }

    public static boolean twoConditions(long r) { return r < 0 || r > (1L << 32) - 1; }

    public static boolean shift(long r) { return r >>> 32 == 0; }

    public static boolean and(long r) { return (r & (~0L << 32)) != 0; }
}