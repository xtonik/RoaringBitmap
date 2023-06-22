package org.roaringbitmap.tiny;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

@Fork(value = 1, jvmArgsPrepend = {"--illegal-access=warn"})
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
@Measurement(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 1000)
public class BitwiseOrVsPlus2Benchmark {

    public int i = 100;
    public int j = 3000000;

    @Benchmark
    public void simple(Blackhole blackhole) {
        blackhole.consume(simple(i, j));
    }

    @Benchmark
    public void bitwiseOr(Blackhole blackhole) {
        blackhole.consume(bitwiseOr(i, j));
    }

    @Benchmark
    public void bitwiseOrAndXor(Blackhole blackhole) {
        blackhole.consume(bitwiseOrAndXor(i, j));
    }

    @Benchmark
    public void bitwiseOrAndXorAndShift(Blackhole blackhole) {
        blackhole.consume(bitwiseOrAndXorAndShift(i, j));
    }

    @Benchmark
    public void bitwiseOrAndShift(Blackhole blackhole) {
        blackhole.consume(bitwiseOrAndShift(i, j));
    }

    @Benchmark
    public void xor(Blackhole blackhole) {
        blackhole.consume(xor(i, j));
    }

    @Benchmark
    public void xorAndShift(Blackhole blackhole) {
        blackhole.consume(xorAndShift(i, j));
    }

    @Benchmark
    public void shift(Blackhole blackhole) {
        blackhole.consume(shift(i, j));
    }

    public int simple(int i, int j) {
        return i * 64 + 63 - Long.numberOfLeadingZeros(j);
    }

    public int bitwiseOr(int i, int j) {
        return i * 64 | 63 - Long.numberOfLeadingZeros(j);
    }

    public int bitwiseOrAndXor(int i, int j) {
        return ((i + 1) * 64 | -(0x1F ^ Long.numberOfLeadingZeros(j))) - 1;
    }

    public int bitwiseOrAndXorAndShift(int i, int j) {
        return ((i + 1) << 6 | -(0x1F ^ Long.numberOfLeadingZeros(j))) - 1;
    }

    public int bitwiseOrAndShift(int i, int j) {
        return i << 6 | 63 - Long.numberOfLeadingZeros(j);
    }

    public int xor(int i, int j) {
        return (i + 1) * 64 - (0x1F ^ Long.numberOfLeadingZeros(j)) - 1;
    }

    public int xorAndShift(int i, int j) {
        return ((i + 1) << 6) - (0x1F ^ Long.numberOfLeadingZeros(j)) - 1;
    }

    public int shift(int i, int j) {
        return (i << 6) + 63 - Long.numberOfLeadingZeros(j);
    }
}