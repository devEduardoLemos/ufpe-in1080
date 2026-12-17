package br.ufpe.in1080.cases.caseA.after;

/**
 * API publica usada pelos testes diferenciais e pelo analisador.
 */
public final class Facade {
    public int execute(int x, int y) {

        return Calculator.calcular(x, y);
    }
}
