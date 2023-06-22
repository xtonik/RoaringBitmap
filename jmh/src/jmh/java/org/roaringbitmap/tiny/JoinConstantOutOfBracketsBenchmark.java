package org.roaringbitmap.tiny;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@Fork(value = 1, jvmArgsPrepend = {"--illegal-access=warn"})
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
public class JoinConstantOutOfBracketsBenchmark {

    public int i = 100;

    @Benchmark
    public void original(Blackhole blackhole) {
        blackhole.consume(original(i));
    }

    @Benchmark
    public void withinBrackets(Blackhole blackhole) {
        blackhole.consume(withinBrackets(i));
    }

    @Benchmark
    public void withinBracketsShift(Blackhole blackhole) {
        blackhole.consume(withinBracketsShift(i));
    }

    public int original(int i) {
        return 4 + ((i + 7) / 8);
    }

    public int withinBrackets(int i) {
        return (i + 7 + 32) / 8;
    }

    public int withinBracketsShift(int i) {
        return (i + 7 + 32) >>> 3;
    }
}