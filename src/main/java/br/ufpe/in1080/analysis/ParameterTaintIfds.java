package br.ufpe.in1080.analysis;

import heros.FlowFunction;
import heros.FlowFunctions;
import heros.InterproceduralCFG;
import heros.flowfunc.Identity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import sootup.analysis.interprocedural.icfg.JimpleBasedInterproceduralCFG;
import sootup.analysis.interprocedural.ifds.DefaultJimpleIFDSTabulationProblem;
import sootup.analysis.interprocedural.ifds.JimpleIFDSSolver;
import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.jimple.Jimple;
import sootup.core.jimple.basic.Value;
import sootup.core.jimple.common.stmt.AbstractDefinitionStmt;
import sootup.core.jimple.common.stmt.JAssignStmt;
import sootup.core.jimple.common.stmt.JIdentityStmt;
import sootup.core.jimple.common.stmt.JReturnStmt;
import sootup.core.jimple.common.stmt.Stmt;
import sootup.core.model.SootMethod;
import sootup.core.model.SourceType;
import sootup.core.types.NullType;
import sootup.java.bytecode.frontend.inputlocation.JavaClassPathAnalysisInputLocation;
import sootup.java.core.views.JavaView;

/**
 * Analise IFDS conservadora de dependencia de parametro para retorno.
 * Uma execucao rastreia uma unica fonte (PARAM_0 ou PARAM_1).
 * Escopo: variaveis locais, expressoes simples e chamadas estaticas.
 */
public final class ParameterTaintIfds {

    private ParameterTaintIfds() {}

    /** Saida verificavel de uma execucao de analise. */
    public record AnalysisResult(
            String className,
            int parameterIndex,
            boolean returnDependsOnParameter,
            long elapsedNanos
    ) {}

    private static boolean same(Value a, Value b) {
        return a != null && b != null && a.equivTo(b);
    }

    static final class Problem extends DefaultJimpleIFDSTabulationProblem<
            Value, InterproceduralCFG<Stmt, SootMethod>> {

        private final SootMethod entry;
        private final int sourceIndex;
        private final InterproceduralCFG<Stmt, SootMethod> icfg;

        Problem(InterproceduralCFG<Stmt, SootMethod> icfg,
                SootMethod entry, int sourceIndex) {
            super(icfg);
            this.entry = entry;
            this.sourceIndex = sourceIndex;
            this.icfg = icfg;
        }

        @Override
        public Map<Stmt, Set<Value>> initialSeeds() {
            Stmt first = entry.getBody().getStmts().get(0);
            return Map.of(first, Set.of(zeroValue()));
        }

        @Override
        protected Value createZeroValue() {
            return Jimple.newLocal("<<zero>>", NullType.getInstance());
        }

        @Override
        protected FlowFunctions<Stmt, Value, SootMethod> createFlowFunctionsFactory() {
            return new FlowFunctions<>() {
                @Override
                public FlowFunction<Value> getNormalFlowFunction(Stmt current, Stmt successor) {
                    // Apenas no metodo de entrada: fonte no parametro escolhido.
                    if (current instanceof JIdentityStmt identity
                            && icfg.getMethodOf(current).equals(entry)
                            && same(identity.getLeftOp(),
                                    entry.getBody().getParameterLocal(sourceIndex))) {
                        Value parameter = identity.getLeftOp();
                        return fact -> {
                            Set<Value> out = new HashSet<>();
                            out.add(fact);
                            if (same(fact, zeroValue())) {
                                out.add(parameter);
                            }
                            return out;
                        };
                    }

                    if (!(current instanceof JAssignStmt assign)) {
                        return Identity.v();
                    }

                    Value left = assign.getLeftOp();
                    Value right = assign.getRightOp();
                    return fact -> {
                        Set<Value> out = new HashSet<>();
                        // Kill na redefinicao de uma variavel local.
                        if (!same(fact, left)) {
                            out.add(fact);
                        }
                        // Value.getUses() retorna Stream<Value> em SootUp 2.0.0.
                        boolean derived = same(right, fact)
                                || right.getUses().anyMatch(v -> same(v, fact));
                        if (derived) {
                            out.add(left);
                        }
                        return out;
                    };
                }

                @Override
                public FlowFunction<Value> getCallFlowFunction(Stmt callSite, SootMethod callee) {
                    if (!callee.hasBody()) {
                        return ignored -> Collections.emptySet();
                    }
                    var invoke = callSite.asInvokableStmt().getInvokeExpr().orElseThrow();
                    var arguments = invoke.getArgs();
                    return fact -> {
                        Set<Value> out = new HashSet<>();
                        if (same(fact, zeroValue())) {
                            out.add(zeroValue());
                        }
                        int count = Math.min(arguments.size(), callee.getParameterCount());
                        for (int i = 0; i < count; i++) {
                            if (same(arguments.get(i), fact)) {
                                out.add(callee.getBody().getParameterLocal(i));
                            }
                        }
                        return out;
                    };
                }

                @Override
                public FlowFunction<Value> getReturnFlowFunction(
                        Stmt callSite, SootMethod callee,
                        Stmt exitStmt, Stmt returnSite) {
                    Value receiver = callSite instanceof AbstractDefinitionStmt definition
                            ? definition.getLeftOp() : null;
                    Value returned = exitStmt instanceof JReturnStmt returnStmt
                            ? returnStmt.getOp() : null;
                    return fact -> {
                        Set<Value> out = new HashSet<>();
                        if (same(fact, zeroValue())) {
                            out.add(zeroValue());
                        }
                        if (receiver != null && returned != null && same(fact, returned)) {
                            out.add(receiver);
                        }
                        return out;
                    };
                }

                @Override
                public FlowFunction<Value> getCallToReturnFlowFunction(
                        Stmt callSite, Stmt returnSite) {
                    if (!(callSite instanceof AbstractDefinitionStmt definition)) {
                        return Identity.v();
                    }
                    Value receiver = definition.getLeftOp();
                    return fact -> same(fact, receiver) ? Collections.emptySet() : Set.of(fact);
                }
            };
        }
    }

    public static AnalysisResult analyze(String className, int parameterIndex) {
        if (parameterIndex < 0 || parameterIndex > 1) {
            throw new IllegalArgumentException("Neste experimento use PARAM_0 ou PARAM_1");
        }
        AnalysisInputLocation location = new JavaClassPathAnalysisInputLocation(
                "target/classes", SourceType.Application, Collections.emptyList());
        JavaView view = new JavaView(location);
        var type = view.getIdentifierFactory().getClassType(className);
        var klass = view.getClass(type).orElseThrow(
                () -> new IllegalArgumentException("Classe nao encontrada: " + className));
        SootMethod entry = klass.getMethodsByName("execute").iterator().next();
        if (entry.getParameterCount() <= parameterIndex) {
            throw new IllegalArgumentException("Parametro inexistente: " + parameterIndex);
        }

        var icfg = new JimpleBasedInterproceduralCFG(
                view, Collections.singletonList(entry.getSignature()), false, false);
        Problem problem = new Problem(icfg, entry, parameterIndex);
        var solver = new JimpleIFDSSolver<Value,
                InterproceduralCFG<Stmt, SootMethod>>(problem);
        long started = System.nanoTime();
        solver.solve(entry.getDeclaringClassType().getClassName());
        long elapsed = System.nanoTime() - started;

        boolean depends = false;
        for (Stmt stmt : entry.getBody().getStmts()) {
            if (stmt instanceof JReturnStmt returnStmt) {
                Value value = returnStmt.getOp();
                if (solver.ifdsResultsAt(stmt).stream().anyMatch(v -> same(v, value))) {
                    depends = true;
                }
            }
        }
        return new AnalysisResult(className, parameterIndex, depends, elapsed);
    }

    public static void main(String[] args) {
        String className = args.length > 0
                ? args[0] : "br.ufpe.in1080.cases.caseA.before.Facade";
        int parameterIndex = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        AnalysisResult result = analyze(className, parameterIndex);
        System.out.printf("Entry: %s%n", result.className());
        System.out.printf("Source: PARAM_%d%n", result.parameterIndex());
        System.out.printf("RETURN depends on PARAM_%d: %s%n",
                result.parameterIndex(), result.returnDependsOnParameter());
        System.out.printf("Analysis time: %.3f ms%n", result.elapsedNanos() / 1_000_000.0);
    }
}
