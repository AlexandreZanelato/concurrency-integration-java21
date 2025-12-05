package br.com.zanelato.concurrency.examples;

public class CpuLoadGenerator {

    // porcentagem de CPU (0..100) por núcleo — simplista
    public static void spin(int percent) {
        int work = Math.max(1, percent);
        while (!Thread.currentThread().isInterrupted()) {
            long busy = System.nanoTime() + (work * 1_000_000);
            while (System.nanoTime() < busy) {
                // busy-loop
                double x = Math.sqrt(System.nanoTime() & 0xffff);
            }
            try {
                Thread.sleep(100 - Math.min(90, percent));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

}
