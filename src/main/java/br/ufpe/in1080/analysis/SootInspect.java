package br.ufpe.in1080.analysis;

import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.model.SootMethod;
import sootup.core.model.SourceType;
import sootup.java.bytecode.frontend.inputlocation.JavaClassPathAnalysisInputLocation;
import sootup.java.core.JavaSootClass;
import sootup.java.core.types.JavaClassType;
import sootup.java.core.views.JavaView;

import java.util.Collections;

/**
 * Etapa 1: bytecode -> Jimple e inspecao de metodos, sem calcular dependencias.
 */
public final class SootInspect {
    public static void main(String[] args) {
        String binaryClass = args.length > 0 ? args[0] :
                "br.ufpe.in1080.cases.caseA.before.Facade";
        AnalysisInputLocation location = new JavaClassPathAnalysisInputLocation(
                "target/classes",
                SourceType.Application,
                Collections.emptyList()
        );
        JavaView view = new JavaView(location);

        JavaClassType type = view.getIdentifierFactory().getClassType(binaryClass);

        JavaSootClass klass = view.getClass(type).orElseThrow();
        
        for (SootMethod m : klass.getMethods()) {
            if (!m.hasBody()) continue;
            System.out.println("METHOD " + m.getSignature());
            m.getBody().getStmts().forEach(s -> System.out.println("  " + s));
        }
    }
}
