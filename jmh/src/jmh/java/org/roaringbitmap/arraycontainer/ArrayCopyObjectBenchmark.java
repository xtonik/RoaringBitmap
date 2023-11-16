package org.roaringbitmap.arraycontainer;


import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 5, timeUnit = TimeUnit.MILLISECONDS, time = 200)
@Measurement(iterations = 10, timeUnit = TimeUnit.MILLISECONDS, time = 200)
@BenchmarkMode(Mode.Throughput)
public class ArrayCopyObjectBenchmark {

    @Param({//"100","200","500","1000",
            //"1","7","8","9","10",
            //"20","50","100","1000"//,"10000"
            "4096",
            //"8192",
            //"16384",
            //"20000","30000","35000","65537"
             })
    public int length;

    public String[] a1, a2;

    @Setup(Level.Invocation)
    public void prepare() {
        a1 = new String[length];
        a2 = new String[length+100];
        Random r= new Random();
        for (int i = 0; i < length; i++) {
            a1[i] = String.valueOf((char)(i));
        }
    }

    @Benchmark
    public void arrayCopy(Blackhole blackhole) {
        System.arraycopy(a1, 0, a2, 50, a1.length);
        blackhole.consume(a2);
    }

    @Benchmark
    public void iterate(Blackhole blackhole) {
        for (int i = 0, j = 50; i < a1.length; i++, j++) {
            a2[j] = a1[i];
        }
        blackhole.consume(a2);
    }

    @Benchmark
    public void allocate(Blackhole blackhole) {
        a2 = new String[length];
        blackhole.consume(a2);
    }
}
