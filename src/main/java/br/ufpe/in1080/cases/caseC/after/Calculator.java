package br.ufpe.in1080.cases.caseC.after;

/**
 * Caso C: dependencia sintatica alterada mesmo resultado; versao after.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {

        return identidade(x);
    }

    private static int identidade(int valor) {
        return valor;
    }
}
