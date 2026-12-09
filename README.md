# IN1080 — Primeira entrega (PoC)

## Objetivo
Quatro pares Java (`caseA` a `caseD`), cada um com versões `before` e `after`, uma fachada pública e um programa de teste diferencial. Integração inicial com SootUp e Heros em `analysis/`.

**Importante:** `BasicIfds` é um *smoke test* real da infraestrutura IFDS (funções identidade), **não** calcula ainda as dependências entrada-saída. Não usar a saída desse smoke test como se fosse a classificação de riscos. A comparação real de taint por fonte pertence à próxima entrega.

## Requisitos
JDK 21 e Maven 3.9+. As dependências Maven exigem Internet no primeiro build.

## Comandos (raiz do projeto)
```
mvn -q -DskipTests compile
mvn -q exec:java -Dexec.mainClass=br.ufpe.in1080.cases.DifferentialRunner
mvn -q exec:java -Dexec.mainClass=br.ufpe.in1080.analysis.SootInspect
mvn -q exec:java -Dexec.mainClass=br.ufpe.in1080.analysis.BasicIfds
```

Trocar a classe: `-Dexec.args=br.ufpe.in1080.cases.caseD.after.Facade`.

## Resultados previstos
A = comportamento preservado / dependências preservadas
B = comportamento alterado / dependências preservadas
C = comportamento preservado / dependências *sintáticas* alteradas (sujeito a otimizações do bytecode/analisador)
D = comportamento alterado / dependências alteradas

Para as entradas fixas, as diferenças dinâmicas esperadas são: A=0, B=4, C=0, D=4. **Esses resultados esperados não são resultados empíricos do solver IFDS.**

## Limitações
Exemplos criados para a disciplina, não provenientes do benchmark de bugs reais; método Move Method, campos, exceções, LLM e análise completa de dependências ainda não implementados. `javac` pode otimizar o Caso C e modificar seu perfil estático; inspecione Jimple antes de rotular a célula 2×2 empiricamente.

## Próximo incremento
Substituir as funções `Identity` de `BasicIfds.Problem` por propagação de fatos `(origem, valor)` (por parâmetro); mapear parâmetros em `callFlow`, ligar retornos em `returnFlow`, implementar `kill/gen` e consultar fatos na instrução `return`, para obter `D_antes(m)` e `D_depois(m)`.
