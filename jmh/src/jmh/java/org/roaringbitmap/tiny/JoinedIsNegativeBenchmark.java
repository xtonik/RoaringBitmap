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
public class JoinedIsNegativeBenchmark {

    @Param({"-123", "123"})
    public int i;

    @Param({"-123", "123"})
    public int j;

    @Benchmark
    public void twoCondition(Blackhole blackhole) { blackhole.consume(twoCondition(i, j)); }

    @Benchmark
    public void bitwiseOr(Blackhole blackhole) { blackhole.consume(bitwiseOr(i, j)); }

    public boolean twoCondition(int i, int j) { return i < 0 || j < 0; }

    public boolean bitwiseOr(int i, int j) { return (i | j) < 0; }
}