package br.ufpe.in1080.cases;

/** Compara entradas identicas; nao depende de SootUp/Heros. */
public final class DifferentialRunner {
    public static void main(String[] args) {
        int[][] inputs = {{5,10},{0,2},{-3,7},{12,-4}};
        for (String id : new String[]{"A","B","C","D"}) {
            int different = 0;
            System.out.println("\nCASE " + id);
            for (int[] in : inputs) {
                int original = evaluate(id, false, in[0], in[1]);
                int changed = evaluate(id, true, in[0], in[1]);
                boolean mismatch = original != changed;
                if (mismatch) different++;
                System.out.printf("x=%d y=%d before=%d after=%d diff=%s%n",
                    in[0], in[1], original, changed, mismatch);
            }
            System.out.println("regressions_for_test_inputs=" + different);
        }
    }
    private static int evaluate(String id, boolean after, int x, int y) {
        return switch (id + (after ? "1":"0")) {
            case "A0" -> br.ufpe.in1080.cases.caseA.before.Calculator.calcular(x,y);
            case "A1" -> br.ufpe.in1080.cases.caseA.after.Calculator.calcular(x,y);
            case "B0" -> br.ufpe.in1080.cases.caseB.before.Calculator.calcular(x,y);
            case "B1" -> br.ufpe.in1080.cases.caseB.after.Calculator.calcular(x,y);
            case "C0" -> br.ufpe.in1080.cases.caseC.before.Calculator.calcular(x,y);
            case "C1" -> br.ufpe.in1080.cases.caseC.after.Calculator.calcular(x,y);
            case "D0" -> br.ufpe.in1080.cases.caseD.before.Calculator.calcular(x,y);
            case "D1" -> br.ufpe.in1080.cases.caseD.after.Calculator.calcular(x,y);
            default -> throw new IllegalArgumentException(id);
        };
    }
}
