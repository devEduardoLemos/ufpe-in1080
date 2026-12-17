package br.ufpe.in1080.cases.caseC.before;

/**
 * API publica usada pelos testes diferenciais e pelo analisador.
 */
public final class Facade {
    public int execute(int x, int y) {

        return Calculator.calcular(x, y);
    }
}
