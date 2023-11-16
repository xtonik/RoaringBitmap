package org.roaringbitmap.arraycontainer;


import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 200)
@Measurement(iterations = 10, timeUnit = TimeUnit.MILLISECONDS, time = 200)
@BenchmarkMode(Mode.Throughput)
public class ArraysFillCharBenchmark {

    @Param({//"100","200","500","1000",
            //"1","7","8","9","10",
            //"20","50","100","1000"//,"10000"
        "10","100","1000"
        //"4096",
            //"8192",
            //"16384",
            //"20000","30000","35000","65537"
             })
    public int length;

    public char[] a1, a2;

    @Setup(Level.Invocation)
    public void prepare() {
        a1 = new char[length+10];
        a2 = new char[length];
        Random r= new Random();
        for (int i = 0; i < length; i++) {
            a2[i] = (char) r.nextInt();
        }
    }

    @Benchmark
    public void arraysCopy(Blackhole blackhole) {
        System.arraycopy(a1, 10, a2, 0, a2.length);
        blackhole.consume(a2);
    }

    @Benchmark
    public void arraysFill(Blackhole blackhole) {
        Arrays.fill(a2, (char) 5L);
        blackhole.consume(a2);
    }
/*    @Benchmark
    public void iterate(Blackhole blackhole) {
        for (int i = 0; i < a2.length; i++) {
            a2[i] = 0;
        }
        blackhole.consume(a2);
    }*/
    @Benchmark
    public void naturals(Blackhole blackhole) {
        for (int i = 0; i < a2.length; i++) {
            a2[i] = (char) i;
        }
        blackhole.consume(a2);
    }

/*    @Benchmark
    public void allocate(Blackhole blackhole) {
        a2 = new char[length];
        blackhole.consume(a2);
    }*/
}
