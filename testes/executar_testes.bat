@echo off
REM Compila original/ e revisado/ e roda os mesmos casos de teste contra os dois.
REM Uso (na raiz do repositorio):  testes\executar_testes.bat
REM Requer JDK 8+ (javac) no PATH. CT12 e CT22 so rodam em Linux (ficam PULADO no Windows).
setlocal
chcp 65001 >nul
cd /d "%~dp0.."
set RAIZ=%CD%

if exist build rmdir /s /q build
if exist testes\area_de_teste rmdir /s /q testes\area_de_teste
mkdir build\original build\revisado build\testes_original build\testes_revisado build\trace testes\area_de_teste
if not exist evidencias mkdir evidencias

echo # Ambiente de execucao> evidencias\ambiente.txt
java -version >> evidencias\ambiente.txt 2>&1
javac -version >> evidencias\ambiente.txt 2>&1

javac -encoding UTF-8 -d build\original original\EstoqueArquivo.java || exit /b 1
javac -encoding UTF-8 -d build\revisado revisado\EstoqueArquivo.java revisado\EstoqueException.java || exit /b 1
javac -encoding UTF-8 -cp build\original -d build\testes_original testes\Casos.java testes\ExecutarTestes.java || exit /b 1
javac -encoding UTF-8 -cp build\revisado -d build\testes_revisado testes\Casos.java testes\ExecutarTestes.java || exit /b 1
javac -encoding UTF-8 -d build\trace testes\trace\T.java testes\trace\EstoqueArquivo.java testes\trace\TraceCaminhos.java || exit /b 1
echo compilacao OK (original, revisado e testes)

cd testes\area_de_teste
java -cp "%RAIZ%\build\original;%RAIZ%\build\testes_original" ExecutarTestes ORIGINAL "%RAIZ%\evidencias\resultados_original.tsv" > "%RAIZ%\evidencias\saida_testes_original.txt"
type "%RAIZ%\evidencias\saida_testes_original.txt"
echo.
java -cp "%RAIZ%\build\revisado;%RAIZ%\build\testes_revisado" ExecutarTestes REVISADO "%RAIZ%\evidencias\resultados_revisado.tsv" > "%RAIZ%\evidencias\saida_testes_revisado.txt"
type "%RAIZ%\evidencias\saida_testes_revisado.txt"
cd /d "%RAIZ%"
java -cp build\trace TraceCaminhos > evidencias\trace_caminhos.txt
type evidencias\trace_caminhos.txt
endlocal
