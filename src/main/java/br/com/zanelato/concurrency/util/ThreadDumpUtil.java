package br.com.zanelato.concurrency.util;

public class ThreadDumpUtil {

    public static void printThreadDump() {
        var map = Thread.getAllStackTraces();
        map.forEach((t, st) -> {
            System.out.println("Thread: " + t.getName() + " state= " + t.getState());
            for (var e : st) System.out.println("  at " + e);
            System.out.println();
        });
    }

}
