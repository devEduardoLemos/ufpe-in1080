package br.ufpe.in1080.analysis;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Compara IFDS before/after e teste diferencial no mesmo metodo publico.
 */
public final class DependencyComparisonRunner {
    private static final int[][] INPUTS = {
            {5, 10},
            {0, 2},
            {-3, 7},
            {12, -4}
    };

    private DependencyComparisonRunner() {
    }

    private static String fqcn(String id, String version) {
        return "br.ufpe.in1080.cases.case" + id + "." + version + ".Facade";
    }

    /**
     * Rastreia PARAM_0 e PARAM_1, em duas execucoes independentes do IFDS.
     */
    private static Set<Integer> dependencies(String className) {
        Set<Integer> origins = new LinkedHashSet<>();
        for (int param = 0; param <= 1; param++) {
            var result = ParameterTaintIfds.analyze(className, param);
            if (result.returnDependsOnParameter()) {
                origins.add(param);
            }
        }
        return origins;
    }

    private static int evaluate(String id, boolean after, int x, int y) {
        return switch (id + (after ? "1" : "0")) {
            case "A0" -> new br.ufpe.in1080.cases.caseA.before.Facade().execute(x, y);
            case "A1" -> new br.ufpe.in1080.cases.caseA.after.Facade().execute(x, y);
            case "B0" -> new br.ufpe.in1080.cases.caseB.before.Facade().execute(x, y);
            case "B1" -> new br.ufpe.in1080.cases.caseB.after.Facade().execute(x, y);
            case "C0" -> new br.ufpe.in1080.cases.caseC.before.Facade().execute(x, y);
            case "C1" -> new br.ufpe.in1080.cases.caseC.after.Facade().execute(x, y);
            case "D0" -> new br.ufpe.in1080.cases.caseD.before.Facade().execute(x, y);
            case "D1" -> new br.ufpe.in1080.cases.caseD.after.Facade().execute(x, y);
            default -> throw new IllegalArgumentException("Caso desconhecido: " + id);
        };
    }

    private static String format(Set<Integer> deps) {
        Set<String> values = new LinkedHashSet<>();
        deps.forEach(index -> values.add("PARAM_" + index));
        return values.toString();
    }

    public static void main(String[] args) {
        System.out.println("CASE | BEFORE DEPS | AFTER DEPS | IFDS CHANGE | DIFF TESTS");
        for (String id : new String[]{"A", "B", "C", "D"}) {
            Set<Integer> before = dependencies(fqcn(id, "before"));
            Set<Integer> after = dependencies(fqcn(id, "after"));

            // Delta D: diferenca simetrica dos conjuntos.
            Set<Integer> delta = new LinkedHashSet<>(before);
            for (int origin : after) {
                if (!delta.add(origin)) {
                    delta.remove(origin);
                }
            }

            int divergences = 0;
            for (int[] input : INPUTS) {
                int original = evaluate(id, false, input[0], input[1]);
                int modified = evaluate(id, true, input[0], input[1]);
                if (original != modified) divergences++;
            }

            System.out.printf("%s | %s | %s | %s | %d/%d%n",
                    id, format(before), format(after), !delta.isEmpty(),
                    divergences, INPUTS.length);
            System.out.println("    deltaD=" + format(delta));
            System.out.println("    classification=" + classification(!delta.isEmpty(), divergences > 0));
        }
    }

    private static String classification(boolean staticAlert, boolean dynamicDifference) {
        if (!staticAlert && !dynamicDifference) return "A: sem alerta e sem divergencia";
        if (!staticAlert) return "B: regressao nao sinalizada pelo IFDS";
        if (!dynamicDifference) return "C: alerta IFDS sem divergencia observada";
        return "D: alerta IFDS e divergencia observada";
    }
}
