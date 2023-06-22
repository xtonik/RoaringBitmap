package org.roaringbitmap.tiny;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@Fork(value = 1, jvmArgsPrepend = {"--illegal-access=warn"})
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
public class ShiftByNumberMod8Benchmark {

    public int i = 1000;

    @Benchmark
    public void modulo(Blackhole blackhole) {
        blackhole.consume(modulo(i));
    }

    @Benchmark
    public void shift(Blackhole blackhole) {
        blackhole.consume(shift(i));
    }

    public int modulo(int i) {
        return 1 << (i % 8);
    }

    public int shift(int i) {
        return 1 << (i & 7);
    }
}