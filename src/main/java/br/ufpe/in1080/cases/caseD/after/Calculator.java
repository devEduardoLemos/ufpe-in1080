package br.ufpe.in1080.cases.caseD.after;

/**
 * Caso D: dependencia alterada e regressao; versao after.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {
        return incremento(y);
    }

    private static int incremento(int valor) {
        return valor + 1;
    }
}
