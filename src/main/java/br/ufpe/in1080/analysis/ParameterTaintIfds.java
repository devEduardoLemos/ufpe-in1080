package br.ufpe.in1080.analysis;

import heros.FlowFunction;
import heros.FlowFunctions;
import heros.InterproceduralCFG;
import heros.flowfunc.Identity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import sootup.analysis.interprocedural.icfg
        .JimpleBasedInterproceduralCFG;
import sootup.analysis.interprocedural.ifds
        .DefaultJimpleIFDSTabulationProblem;
import sootup.analysis.interprocedural.ifds
        .JimpleIFDSSolver;

import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.jimple.Jimple;
import sootup.core.jimple.basic.Value;
import sootup.core.jimple.common.stmt.*;
import sootup.core.model.SootMethod;
import sootup.core.model.SourceType;
import sootup.core.types.NullType;

import sootup.java.bytecode.frontend.inputlocation
        .JavaClassPathAnalysisInputLocation;
import sootup.java.core.views.JavaView;

public final class ParameterTaintIfds {

    private ParameterTaintIfds() {
    }

    public static void main(String[] args) {

        String className = args.length == 0
                ? "br.ufpe.in1080.cases.caseA.before.Facade"
                : args[0];

        AnalysisInputLocation location =
                new JavaClassPathAnalysisInputLocation(
                        "target/classes",
                        SourceType.Application,
                        Collections.emptyList()
                );

        JavaView view = new JavaView(location);

        var type = view.getIdentifierFactory()
                .getClassType(className);

        var klass = view.getClass(type)
                .orElseThrow();

        SootMethod entry = klass
                .getMethodsByName("execute")
                .iterator()
                .next();

        var icfg = new JimpleBasedInterproceduralCFG(
                view,
                Collections.singletonList(
                        entry.getSignature()
                ),
                false,
                false
        );

        Problem problem = new Problem(icfg, entry);

        var solver = new JimpleIFDSSolver<
                Value,
                InterproceduralCFG<Stmt, SootMethod>
                >(problem);

        solver.solve(
                entry.getDeclaringClassType().getClassName()
        );

        System.out.println("================================");
        System.out.println("PARAMETER TAINT IFDS");
        System.out.println("================================");
        System.out.println("Entry: " + entry.getSignature());
        System.out.println("Source: PARAM_0");

        // Fatos nos pontos do metodo de entrada.
        for (Stmt stmt : entry.getBody().getStmts()) {

            System.out.println();
            System.out.println("STMT: " + stmt);
            System.out.println(
                    "FACTS BEFORE: " + solver.ifdsResultsAt(stmt)
            );

            if (stmt instanceof JReturnStmt ret) {

                Value returned = ret.getOp();

                boolean dependsOnParam0 =
                        solver.ifdsResultsAt(stmt)
                                .stream()
                                .anyMatch(f -> f.equivTo(returned));

                System.out.println(
                        "RETURN depends on PARAM_0: "
                                + dependsOnParam0
                );
            }
        }
    }

    static final class Problem
            extends DefaultJimpleIFDSTabulationProblem<
            Value,
            InterproceduralCFG<Stmt, SootMethod>> {

        private final SootMethod entry;
        private final InterproceduralCFG<Stmt, SootMethod> icfg;

        Problem(
                InterproceduralCFG<Stmt, SootMethod> icfg,
                SootMethod entry
        ) {
            super(icfg);
            this.icfg = icfg;
            this.entry = entry;
        }

        // 1. INICIALIZACAO DA ANALISE

        @Override
        public Map<Stmt, Set<Value>> initialSeeds() {

            Stmt first = entry.getBody()
                    .getStmts()
                    .get(0);

            return Map.of(
                    first,
                    Set.of(zeroValue())
            );
        }

        @Override
        protected Value createZeroValue() {
            return Jimple.newLocal(
                    "<<zero>>",
                    NullType.getInstance()
            );
        }

        // 2. FUNCOES DE FLUXO

        @Override
        protected FlowFunctions<Stmt, Value, SootMethod>
        createFlowFunctionsFactory() {

            return new FlowFunctions<>() {

                // NORMAL FLOW
                @Override
                public FlowFunction<Value> getNormalFlowFunction(
                        Stmt current,
                        Stmt successor
                ) {

                    // Fonte: primeiro parametro do metodo publico.
                    if (current instanceof JIdentityStmt id
                            && icfg.getMethodOf(current).equals(entry)
                            && id.getLeftOp().equivTo(
                            entry.getBody().getParameterLocal(0)
                    )) {

                        Value parameter = id.getLeftOp();

                        return source -> {
                            Set<Value> out = new HashSet<>();
                            out.add(source);

                            if (source.equivTo(zeroValue())) {
                                out.add(parameter);
                            }

                            return out;
                        };
                    }

                    // Outras instrucoes de identidade.
                    if (!(current instanceof JAssignStmt assign)) {
                        return Identity.v();
                    }

                    Value left = assign.getLeftOp();
                    Value right = assign.getRightOp();

                    return source -> {

                        Set<Value> out = new HashSet<>();

                        // Kill: sobrescrita do valor anterior.
                        if (!source.equivTo(left)) {
                            out.add(source);
                        }

                        // Gen: dependencias da expressao direita.
                        boolean dependsOnSource =
                                right.equivTo(source)
                                        || right.getUses()
                                        .anyMatch(v -> v.equivTo(source));

                        if (dependsOnSource) {
                            out.add(left);
                        }

                        return out;
                    };
                }

                // CALL FLOW
                @Override
                public FlowFunction<Value> getCallFlowFunction(
                        Stmt callSite,
                        SootMethod callee
                ) {

                    if (!callee.hasBody()) {
                        return source -> Collections.emptySet();
                    }

                    var invoke = callSite
                            .asInvokableStmt()
                            .getInvokeExpr()
                            .orElseThrow();

                    var args = invoke.getArgs();

                    return source -> {

                        Set<Value> out = new HashSet<>();

                        if (source.equivTo(zeroValue())) {
                            out.add(zeroValue());
                        }

                        for (int i = 0; i < args.size(); i++) {

                            if (args.get(i).equivTo(source)) {
                                out.add(
                                        callee.getBody()
                                                .getParameterLocal(i)
                                );
                            }
                        }

                        return out;
                    };
                }

                // RETURN FLOW
                @Override
                public FlowFunction<Value> getReturnFlowFunction(
                        Stmt callSite,
                        SootMethod callee,
                        Stmt exitStmt,
                        Stmt returnSite
                ) {

                    Value receiver =
                            callSite instanceof AbstractDefinitionStmt def
                                    ? def.getLeftOp()
                                    : null;

                    Value returned =
                            exitStmt instanceof JReturnStmt ret
                                    ? ret.getOp()
                                    : null;

                    return source -> {

                        Set<Value> out = new HashSet<>();

                        if (source.equivTo(zeroValue())) {
                            out.add(zeroValue());
                        }

                        if (receiver != null
                                && returned != null
                                && source.equivTo(returned)) {

                            out.add(receiver);
                        }

                        return out;
                    };
                }

                // CALL-TO-RETURN FLOW
                @Override
                public FlowFunction<Value>
                getCallToReturnFlowFunction(
                        Stmt callSite,
                        Stmt returnSite
                ) {

                    if (!(callSite
                            instanceof AbstractDefinitionStmt def)) {
                        return Identity.v();
                    }

                    Value receiver = def.getLeftOp();

                    return source -> {

                        if (source.equivTo(receiver)) {
                            return Collections.emptySet();
                        }

                        return Set.of(source);
                    };
                }
            };
        }
    }
}
