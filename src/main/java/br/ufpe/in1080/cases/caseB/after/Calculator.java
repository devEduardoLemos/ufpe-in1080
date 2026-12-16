package br.ufpe.in1080.cases.caseB.after;

/**
 * Caso B: regressao mesma dependencia; versao after.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {

        return incremento(x);
    }

    private static int incremento(int valor) {
        return valor + 2;
    }
}
