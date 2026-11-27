#!/bin/sh
# Compila original/ e revisado/ e roda os mesmos casos de teste contra os dois.
# Uso (na raiz do repositório):  sh testes/executar_testes.sh
# Requer JDK 8+ (javac) no PATH. Os testes CT12 e CT22 só rodam em Linux (ficam PULADO nos demais).
set -e
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
cd "$RAIZ"

rm -rf build testes/area_de_teste
mkdir -p build/original build/revisado build/testes_original build/testes_revisado build/trace testes/area_de_teste evidencias

{ echo "# Ambiente de execução"; java -version 2>&1; javac -version 2>&1; uname -a 2>/dev/null || true; } > evidencias/ambiente.txt

javac -encoding UTF-8 -d build/original original/EstoqueArquivo.java
javac -encoding UTF-8 -d build/revisado revisado/*.java
javac -encoding UTF-8 -cp build/original -d build/testes_original testes/Casos.java testes/ExecutarTestes.java
javac -encoding UTF-8 -cp build/revisado -d build/testes_revisado testes/Casos.java testes/ExecutarTestes.java
javac -encoding UTF-8 -d build/trace testes/trace/*.java
echo "compilação OK (original, revisado e testes)"

cd testes/area_de_teste
java -cp "$RAIZ/build/original:$RAIZ/build/testes_original" ExecutarTestes ORIGINAL "$RAIZ/evidencias/resultados_original.tsv" | tee "$RAIZ/evidencias/saida_testes_original.txt"
echo
java -cp "$RAIZ/build/revisado:$RAIZ/build/testes_revisado" ExecutarTestes REVISADO "$RAIZ/evidencias/resultados_revisado.tsv" | tee "$RAIZ/evidencias/saida_testes_revisado.txt"

echo
cd "$RAIZ"
java -cp build/trace TraceCaminhos | tee evidencias/trace_caminhos.txt
