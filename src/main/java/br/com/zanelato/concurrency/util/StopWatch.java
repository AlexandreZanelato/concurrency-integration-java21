package br.com.zanelato.concurrency.util;

public class StopWatch {

    private final long start = System.nanoTime();
    public long elapsedMillil() {
        return (System.nanoTime() -start) / 1_000_000;
    }

}
