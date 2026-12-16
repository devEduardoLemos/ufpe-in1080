package br.ufpe.in1080.cases.caseB.before;

/**
 * Caso B: regressao mesma dependencia; versao before.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {

        return x + 1;
    }

}
