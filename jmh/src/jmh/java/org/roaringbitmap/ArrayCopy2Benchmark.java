package org.roaringbitmap;

import org.openjdk.jmh.annotations.*;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@Warmup(iterations = 5, time = 100, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 10, time = 200, timeUnit = TimeUnit.MILLISECONDS)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class ArrayCopy2Benchmark  {

    @Param({//"100","200","500","1000",
            //"1","7","8","9","10",
            //"20","50","100","1000"//,"10000"
            "4096",
            //"8192",
            //"16384",
            //"20000","30000","35000","65537"
             })
    public int length;

    public long[] a1, a2;

    @Setup(Level.Iteration)
    public void prepare() {
        a1 = new long[length];
            a2 = new long[length*4];
        Random r= new Random();
        for (int i = 0; i < length; i++) {
            a1[i] = r.nextLong();
        }
    }

    @Benchmark
    public long[] arrayCopy() {
        System.arraycopy(a1, 0, a2, 5000, a1.length);
        return a2;
    }

    @Benchmark
    public long[] iterate() {
        for (int i = 0, j = 5000; i < a1.length; i++, j++) {
            a2[j] = a1[i];
        }
        return a2;
    }

    @Benchmark
    public long[] allocate() {
        a2 = new long[length];
        return a2;
    }
}
