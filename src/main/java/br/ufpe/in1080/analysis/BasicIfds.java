
package br.ufpe.in1080.analysis;

import heros.FlowFunction;
import heros.FlowFunctions;
import heros.InterproceduralCFG;
import heros.flowfunc.Identity;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import sootup.analysis.interprocedural.ifds.DefaultJimpleIFDSTabulationProblem;
import sootup.analysis.interprocedural.ifds.JimpleIFDSSolver;
import sootup.analysis.interprocedural.icfg.JimpleBasedInterproceduralCFG;

import sootup.core.jimple.Jimple;
import sootup.core.jimple.basic.Value;
import sootup.core.jimple.common.stmt.Stmt;
import sootup.core.model.SootMethod;
import sootup.core.types.NullType;
import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.model.SourceType;

import sootup.java.bytecode.frontend.inputlocation.JavaClassPathAnalysisInputLocation;
import sootup.java.core.views.JavaView;

/**
 * Pilot test do solucionador IFDS.
 *
 * Objetivo:
 * Verificar o carregamento das classes, a construção
 * do ICFG e a execução básica do solver Heros.
 *
 * Ainda não implementa a análise de dependências
 * entre parâmetros e valores retornados.
 */
public final class BasicIfds {

  private BasicIfds() {
  }

  static final class Problem
          extends DefaultJimpleIFDSTabulationProblem<
          Value,
          InterproceduralCFG<Stmt, SootMethod>> {

    private final SootMethod entry;

    Problem(
            InterproceduralCFG<Stmt, SootMethod> cfg,
            SootMethod entry
    ) {
      super(cfg);
      this.entry = entry;
    }

    @Override
    public Map<Stmt, Set<Value>> initialSeeds() {

      Stmt firstStmt = entry.getBody()
              .getStmts()
              .get(0);

      return Map.of(
              firstStmt,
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

    @Override
    protected FlowFunctions<Stmt, Value, SootMethod>
    createFlowFunctionsFactory() {

      return new FlowFunctions<>() {

        @Override
        public FlowFunction<Value> getNormalFlowFunction(
                Stmt current,
                Stmt successor
        ) {
          return Identity.v();
        }

        @Override
        public FlowFunction<Value> getCallFlowFunction(
                Stmt callSite,
                SootMethod callee
        ) {
          return Identity.v();
        }

        @Override
        public FlowFunction<Value> getReturnFlowFunction(
                Stmt callSite,
                SootMethod callee,
                Stmt exitStmt,
                Stmt returnSite
        ) {
          return Identity.v();
        }

        @Override
        public FlowFunction<Value> getCallToReturnFlowFunction(
                Stmt callSite,
                Stmt returnSite
        ) {
          return Identity.v();
        }
      };
    }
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

    var problem = new Problem(icfg, entry);

    var solver = new JimpleIFDSSolver<
            Value,
            InterproceduralCFG<Stmt, SootMethod>
            >(problem);

    solver.solve(
            entry.getDeclaringClassType()
                    .getClassName()
    );

    for (Stmt stmt : entry.getBody().getStmts()) {

      System.out.println(
              stmt + " | IFDS facts = "
                      + solver.ifdsResultsAt(stmt)
      );
    }

    System.out.println(
            "IFDS solver finished; "
                    + "dependency analysis NOT YET implemented."
    );
  }
}
