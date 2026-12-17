package br.ufpe.in1080.cases.caseC.before;

/**
 * Caso C: dependencia sintatica alterada mesmo resultado; versao before.
 */
public final class Calculator {
    private Calculator() {
    }

    public static int calcular(int x, int y) {

        return x + y * 0;
    }

}
