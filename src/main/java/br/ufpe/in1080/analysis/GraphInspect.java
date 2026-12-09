package br.ufpe.in1080.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import sootup.analysis.interprocedural.icfg
        .JimpleBasedInterproceduralCFG;

import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.jimple.common.stmt.Stmt;
import sootup.core.model.SootMethod;
import sootup.core.model.SourceType;

import sootup.java.bytecode.frontend.inputlocation
        .JavaClassPathAnalysisInputLocation;

import sootup.java.core.views.JavaView;

/**
 * Inspeciona CFGs e conexoes interprocedurais.
 * <p>
 * Nao executa os metodos Java analisados.
 * Nao executa o solver IFDS.
 */
public final class GraphInspect {

    private GraphInspect() {
    }

    public static void main(String[] args) {

        String className = args.length > 0
                ? args[0]
                : "br.ufpe.in1080.cases.caseA.before.Facade";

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

        System.out.println("=================================");
        System.out.println("CFG / ICFG INSPECTOR");
        System.out.println("=================================");
        System.out.println("Entry: " + entry.getSignature());

        // Primeiro: CFG local do metodo de entrada.
        printCfg(icfg, entry);

        // Segundo: chamadas para outros metodos.
        printCalls(icfg, entry);

        // Terceiro: percorre os metodos alcançaveis.
        Set<SootMethod> visited = new LinkedHashSet<>();
        inspectReachable(icfg, entry, visited);

        System.out.println();
        System.out.println("Total de metodos visitados: "
                + visited.size());
    }

    private static void printCfg(
            JimpleBasedInterproceduralCFG icfg,
            SootMethod method
    ) {
        System.out.println();
        System.out.println("=================================");
        System.out.println("CFG: " + method.getSignature());
        System.out.println("=================================");

        for (Stmt stmt : method.getBody().getStmts()) {

            System.out.println();
            System.out.println("NODE: " + stmt);

            System.out.println("  Successors:");

            for (Stmt successor : icfg.getSuccsOf(stmt)) {
                System.out.println("    -> " + successor);
            }

            System.out.println("  Predecessors:");

            for (Stmt predecessor : icfg.getPredsOf(stmt)) {
                System.out.println("    <- " + predecessor);
            }

            System.out.println(
                    "  Is call: " + icfg.isCallStmt(stmt)
            );

            System.out.println(
                    "  Is exit: " + icfg.isExitStmt(stmt)
            );
        }
    }

    private static void printCalls(
            JimpleBasedInterproceduralCFG icfg,
            SootMethod method
    ) {
        System.out.println();
        System.out.println("CALLS FROM: "
                + method.getSignature());

        for (Stmt stmt : method.getBody().getStmts()) {

            if (!icfg.isCallStmt(stmt)) {
                continue;
            }

            System.out.println();
            System.out.println("CALL SITE: " + stmt);

            for (SootMethod callee
                    : icfg.getCalleesOfCallAt(stmt)) {

                System.out.println(
                        "  CALLEE: " + callee.getSignature()
                );

                System.out.println("  Entry points:");

                for (Stmt start
                        : icfg.getStartPointsOf(callee)) {

                    System.out.println("    -> " + start);
                }
            }

            System.out.println("  Return sites:");

            for (Stmt returnSite
                    : icfg.getReturnSitesOfCallAt(stmt)) {

                System.out.println(
                        "    -> " + returnSite
                );
            }
        }
    }

    private static void inspectReachable(
            JimpleBasedInterproceduralCFG icfg,
            SootMethod method,
            Set<SootMethod> visited
    ) {
        if (!visited.add(method)) {
            return;
        }

        for (Stmt stmt : method.getBody().getStmts()) {

            if (!icfg.isCallStmt(stmt)) {
                continue;
            }

            for (SootMethod callee
                    : icfg.getCalleesOfCallAt(stmt)) {

                if (!callee.hasBody()) {
                    continue;
                }

                System.out.println();
                System.out.println("INTERPROCEDURAL EDGE:");
                System.out.println(
                        method.getSignature()
                );
                System.out.println(
                        "    --> " + callee.getSignature()
                );

                printCfg(icfg, callee);

                inspectReachable(icfg, callee, visited);
            }
        }
    }
}
