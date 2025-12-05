package br.com.zanelato.concurrency;

public class Main {
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "no-batch";
        Runner.run(mode);
    }

}