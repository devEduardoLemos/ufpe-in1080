package br.ufpe.in1080.cases.caseA.after;

/**
 * Caso A: extract correto; versao after.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {
        return incremento(x);
    }

    private static int incremento(int valor) {
        return valor + 1;
    }
}
