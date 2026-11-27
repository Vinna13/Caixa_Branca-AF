# Atividade de Caixa Branca — Cenário 2: estoque por CSV

**Aluno:** Vinícius Lima · Análise e Desenvolvimento de Sistemas (Unifacens)
**RA:** 251269
**Código-base:** `EstoqueArquivo` · **Métodos com grafo:** `consultarQuantidade(...)` e `registrarSaida(...)`

## 1. Introdução e cenário

Cenário **2 — estoque por arquivo CSV**. A classe lê o saldo de um produto em `estoque.csv` (`codigo;quantidade`), registra saídas em `movimentacoes.txt` e guarda o código da última saída. `getUltimaMovimentacao()` é só um *getter* e não tem grafo.

**Resultado em uma linha:** 24 ocorrências na análise estática (2 críticas, 7 altas); V(G) = 5 e 4; nos 24 testes o original **passou 7, falhou 16 e teve 1 não executável**, e a versão revisada **passou 24**.

```
original/     código-base sem alterações
revisado/     versão corrigida (EstoqueArquivo + EstoqueException)
testes/       Casos.java, ExecutarTestes.java, trace/, executar_testes.sh/.bat
diagramas/    fluxo_*.drawio (fonte) e fluxo_*.png
evidencias/   saídas dos testes, trace e ambiente
PLANO_DE_TESTE.xlsx   aba CAIXA BRANCO (ESTÁTICO)
README.md
```

## 2. Como executar

Requer JDK 8+ (`javac` no PATH). Na raiz do repositório:

Linux / macOS / WSL / Git Bash:

```bash
sh testes/executar_testes.sh
```

Windows (cmd):

```bat
testes\executar_testes.bat
```

Compila `original/` e `revisado/`, roda os **mesmos 24 testes** nos dois e o trace de caminhos; grava tudo em `evidencias/`. Para compilar só a versão revisada:

```bash
javac -encoding UTF-8 -d build/revisado revisado/*.java
```

E para usá-la em um programa (`registrarSaida` devolve `true` se registrou e `false` se o saldo é insuficiente; falhas de leitura/gravação lançam `EstoqueException`):

```java
EstoqueArquivo estoque = new EstoqueArquivo();
boolean ok = estoque.registrarSaida("A001", 3);
```

Notas: os testes usam a pasta `testes/area_de_teste/`; cada caso roda em uma JVM própria (o original vaza arquivos abertos); `CT12` e `CT22` só rodam em Linux (no Windows ficam "pulado"); no original, "falhou" = defeito do legado confirmado. Resultados deste relatório: Linux, OpenJDK 21 (`evidencias/ambiente.txt`).

## 3. Análise estática

24 ocorrências (2 críticas, 7 altas, 8 médias, 7 baixas). Descrição completa, **justificativa da severidade**, risco e recomendação de cada uma: `PLANO_DE_TESTE.xlsx`, aba **CAIXA BRANCO (ESTÁTICO)**. Linhas referem-se a `original/EstoqueArquivo.java`.

| ID | Local | Categoria | Severidade | Ocorrência |
|---|---|---|---|---|
| EST-01 | consultarQuantidade, l.13 | Recursos externos | Alta | Leitor nunca é fechado (vazamento de descritores) |
| EST-02 | consultarQuantidade, l.22-24 | Tratamento de exceções | Alta | `catch` vazio: erro de leitura vira `0` |
| EST-03 | consultarQuantidade, l.18 | Validação de entrada | Alta | `parseInt` sem validação (`NumberFormatException` não tratada) |
| EST-04 | consultarQuantidade, l.16-18 | Condições de borda | Alta | `colunas[1]` sem checar tamanho (`ArrayIndexOutOfBounds`) |
| EST-05 | consultarQuantidade, l.10 / registrarSaida, l.28 | Validação de entrada | Média | `codigo` nulo/vazio é aceito |
| EST-06 | consultarQuantidade, l.11 e l.25 | Retornos / design da API | Alta | Retorno `0` ambíguo (não cadastrado, saldo 0 ou erro) |
| EST-07 | consultarQuantidade, l.18 | Condições de borda | Média | Quantidade negativa no arquivo é aceita |
| EST-08 | consultarQuantidade, l.16-18 | Robustez / legibilidade | Baixa | Sem `trim`: espaços quebram a busca |
| EST-09 | consultarQuantidade, l.13 / registrarSaida, l.32 | Boas práticas / portabilidade | Média | Caminhos fixos e charset padrão da plataforma |
| EST-10 | consultarQuantidade, l.15-20 | Falhas lógicas | Baixa | Código duplicado: primeira linha vence, sem aviso |
| EST-11 | registrarSaida, l.32-35 | Recursos externos / falha lógica | Crítica | `FileWriter` sem flush/close: retorna `true` sem gravar |
| EST-12 | registrarSaida, l.36-38 | Tratamento de exceções | Alta | `catch` vazio: erro de gravação vira `false` |
| EST-13 | registrarSaida, l.28-35 | Falhas lógicas | Crítica | Saldo nunca baixa em `estoque.csv` |
| EST-14 | registrarSaida, l.30 | Validação de entrada / condições de borda | Alta | Quantidade 0 ou negativa é aceita |
| EST-15 | registrarSaida, l.29-33 | Concorrência | Média | Consulta e gravação não atômicas (corrida) |
| EST-16 | registrarSaida, l.33 | Segurança | Média | Código com `;`/quebra de linha forja registros |
| EST-17 | registrarSaida, l.33 | Boas práticas / auditoria | Baixa | Log sem data/hora e com `\n` fixo |
| EST-18 | Atributo ultimaMovimentacao, l.8, l.34, l.43-45 | Estado dos atributos / nomenclatura | Média | `ultimaMovimentacao` atribuída antes de persistir |
| EST-19 | Classe e métodos públicos, l.6-45 | Documentação | Baixa | Sem Javadoc nos métodos públicos |
| EST-20 | consultarQuantidade, l.11 / registrarSaida, l.28 | Nomenclatura / legibilidade | Baixa | `quantidade` com dois significados |
| EST-21 | Classe EstoqueArquivo (todos os métodos) | Responsabilidades / organização | Média | Parsing, regra de negócio e log na mesma classe |
| EST-22 | consultarQuantidade, l.13 / registrarSaida, l.32 | Testabilidade | Média | Leitor/escritor criados dentro do método (não testável) |
| EST-23 | registrarSaida, l.28-40 | Legibilidade | Baixa | Dois `return` com `catch` vazio no meio |
| EST-24 | consultarQuantidade, l.13-21 | Desempenho / redundância | Baixa | Arquivo relido a cada consulta |

**Em destaque:** (1) o `FileWriter` (l.32) nunca é fechado nem recebe flush, então a saída **não chega ao arquivo**, mas o método devolve `true`; (2) `registrarSaida` não baixa o saldo, então saídas repetidas passam; (3) os dois `catch` vazios (l.22-24 e l.36-38) transformam falha de E/S em `0` ou `false`.

## 4. Grafos de fluxo e convenções

**Convenções:**
- Nós = blocos sequenciais ou decisões (`while` com término do laço e `if`; não há `for`/`switch`). `break` e `return` contam na topologia.
- `registrarSaida` tem dois `return`, então há um nó de saída **FIM (nó 8)**; sem ele V(G) seria subestimado.
- **Exceções modeladas:** só `IOException` (a única capturada): nós 2→7 (abrir `estoque.csv`) e 3→7 (`readLine`) em `consultarQuantidade`; nós 3→6 (abrir `movimentacoes.txt`) e 4→6 (`write`) em `registrarSaida`.
- **Não modeladas:** `NumberFormatException` e `ArrayIndexOutOfBoundsException` (nó 6, l.18), que não têm `catch` e saem do método. São tratadas como defeitos (`CT07`, `CT08`).
- P = 1 em cada grafo. A chamada a `consultarQuantidade` no nó 1 de `registrarSaida` é um comando sequencial; a interação está na seção 6.

**`consultarQuantidade`** — arestas: `1→2, 2→3, 2→7, 3→4, 3→8, 3→7, 4→5, 5→6, 5→3, 6→8, 7→8`

![consultarQuantidade](diagramas/fluxo_consultarQuantidade.png)

**`registrarSaida`** — arestas: `1→2, 2→3, 2→7, 3→4, 3→6, 4→5, 4→6, 5→8, 6→7, 7→8`

![registrarSaida](diagramas/fluxo_registrarSaida.png)

## 5. Cálculo de V(G) (sobre o código original)

| Método | N | E | P | V(G) = E − N + 2P | Decisões + 1 | Regiões |
|---|---|---|---|---|---|---|
| `consultarQuantidade` | 8 | 11 | 1 | 11 − 8 + 2 = **5** | nó 2, nó 3 (×2), nó 5 = 4 → **5** | R1…R5 = **5** |
| `registrarSaida` | 8 | 10 | 1 | 10 − 8 + 2 = **4** | nó 2, nó 3, nó 4 = 3 → **4** | R1…R4 = **4** |

Convenção: cada instrução que pode lançar `IOException` dentro de um `try` conta como uma decisão (aresta para o `catch`); a região externa conta como região. Não há `switch` nestes métodos (se houvesse, cada `case` com saída própria contaria como uma decisão a mais).

## 6. Caminhos básicos independentes

**`consultarQuantidade` (V(G) = 5)**

| Caminho | Nós | Condição |
|---|---|---|
| C1 | 1-2-3-8 | arquivo existe e está vazio |
| C2 | 1-2-7-8 | arquivo não existe (`FileNotFoundException`) |
| C3 | 1-2-3-7-8 | `IOException` em `readLine` |
| C4 | 1-2-3-4-5-6-8 | código na 1ª linha (`break`) |
| C5 | 1-2-3-4-5-3-4-5-6-8 | código na 2ª linha (uma volta do laço) |

**`registrarSaida` (V(G) = 4)**

| Caminho | Nós | Condição |
|---|---|---|
| S1 | 1-2-3-4-5-8 | saldo suficiente e gravação ok → `true` |
| S2 | 1-2-7-8 | saldo insuficiente → `false` |
| S3 | 1-2-3-6-7-8 | `IOException` ao abrir `movimentacoes.txt` → `false` |
| S4 | 1-2-3-4-6-7-8 | `IOException` no `write` → `false` |

Cada caminho traz ao menos uma aresta nova e juntos cobrem todas (11 e 10). O percurso `1-2-3-4-5-3-4-5-3-8` (código inexistente) é combinação linear dos anteriores e é executado em `CT04`.

**Interação entre os métodos:** com quantidade > 0, S1 exige que a consulta passe por C4/C5 (achar o produto com saldo suficiente). S2 ocorre com saldo insuficiente **ou** com qualquer falha escondida da consulta (C1, C2, C3 devolvem 0) — é o defeito de `CT23`.

**Comprovação:** uma cópia instrumentada do original (`testes/trace/`, não é o código entregue) registra os nós percorridos. Todos os caminhos C1–C5 e S1–S4 conferem com o previsto (`evidencias/trace_caminhos.txt`).

## 7. Casos de teste e resultados

Os mesmos 24 casos rodam contra o original e o revisado; o "esperado" é o comportamento **correto**. Evidência reproduzível: ao rodar `testes/executar_testes.sh` (ou `.bat`), cada caso aparece com o rótulo `[CTxx]` em `evidencias/saida_testes_original.txt` e `evidencias/saida_testes_revisado.txt`.

### 7.1 Matriz de casos

| ID | Método | Caminho(s) | Entrada | Pré-condição | Resultado esperado | Evidência |
|---|---|---|---|---|---|---|
| CT01 | consultarQuantidade | C1 | `"A001"` | `estoque.csv` existe e está vazio | `0` | `[CT01]` |
| CT02 | consultarQuantidade | C4 | `"A001"` | `estoque.csv` com `A001;10` | `10` | `[CT02]` |
| CT03 | consultarQuantidade | C5 | `"B002"` | `A001;10` e `B002;25` | `25` | `[CT03]` |
| CT04 | consultarQuantidade | C1+C5 | `"Z999"` | `A001;10` e `B002;25` | `0` | `[CT04]` |
| CT05 | consultarQuantidade | C2 | `"A001"` | `estoque.csv` não existe | `exceção EstoqueException` | `[CT05]` |
| CT06 | consultarQuantidade | C3 | `"A001"` | `A001;10`, mas o leitor lança `IOException` em `readLine` (*test double*) | `exceção EstoqueException` | `[CT06]` |
| CT07 | consultarQuantidade | C4 (exceção no nó 6) | `"A001"` | linha `A001` (sem `;`) | `exceção EstoqueException` | `[CT07]` |
| CT08 | consultarQuantidade | C4 (exceção no nó 6) | `"A001"` | linha `A001;abc` | `exceção EstoqueException` | `[CT08]` |
| CT09 | consultarQuantidade | C1 + volta do laço | `null` | `A001;10` | `exceção IllegalArgumentException` | `[CT09]` |
| CT10 | consultarQuantidade | C5 (com linha em branco) | `"B002"` | `A001;10`, linha em branco, `B002;5` | `5` | `[CT10]` |
| CT11 | consultarQuantidade | C4 | `"A001"` | linha `A001;-5` | `exceção EstoqueException` | `[CT11]` |
| CT12 | consultarQuantidade | C4 ×300 | `"A001"` ×300 | `A001;10`; Linux (`/proc/self/fd`) | `crescimento de descritores <= 5` | `[CT12]` |
| CT13 | registrarSaida | S1 | `("A001", 3)` | `A001;10`; sem `movimentacoes.txt` | `retorno=true; movimentacoes.txt="A001;3\n"; ultima=A001` | `[CT13]` |
| CT14 | registrarSaida + consultarQuantidade | S1 + C5 | `("B002", 3)`, depois consulta de `B002` e `A001` | `A001;10` e `B002;25` | `saida=true; B002=22; A001=10` | `[CT14]` |
| CT15 | registrarSaida | S2 | `("A001", 11)` | `A001;10` | `retorno=false; ultima=""; movimentacoes.txt=<inexistente>` | `[CT15]` |
| CT16 | registrarSaida | S1 (limite) | `("A001", 10)` | `A001;10` | `true` | `[CT16]` |
| CT17 | registrarSaida | S1 / validação | `("A001", 0)` | `A001;10` | `exceção IllegalArgumentException` | `[CT17]` |
| CT18 | registrarSaida | S1 / validação | `("A001", -5)` | `A001;10` | `exceção IllegalArgumentException` | `[CT18]` |
| CT19 | registrarSaida | S2 / validação | `(null, 1)` | `A001;10` | `exceção IllegalArgumentException` | `[CT19]` |
| CT20 | registrarSaida | S2 / validação | `("A001;9", 1)` | `A001;10` | `exceção IllegalArgumentException` | `[CT20]` |
| CT21 | registrarSaida | S3 | `("A001", 3)` | `A001;10`; `movimentacoes.txt` é um diretório | `exceção EstoqueException` | `[CT21]` |
| CT22 | registrarSaida | S4 | código de 9000 caracteres, quantidade 3 | estoque com esse código e saldo 10; `movimentacoes.txt` aponta para `/dev/full` (Linux) | `exceção EstoqueException` | `[CT22]` |
| CT23 | registrarSaida (+ consultarQuantidade) | C2 → S2 | `("A001", 1)` | `estoque.csv` não existe | `exceção EstoqueException` | `[CT23]` |
| CT24 | registrarSaida | S1 ×2 | `("A001", 3)` e depois `("A001", 8)` | `A001;10` | `primeira=true; segunda=false` | `[CT24]` |

### 7.2 Resultados observados

| ID | Original: observado | Situação | Revisado: observado | Situação |
|---|---|---|---|---|
| CT01 | `0` | ✅ passou | `0` | ✅ passou |
| CT02 | `10` | ✅ passou | `10` | ✅ passou |
| CT03 | `25` | ✅ passou | `25` | ✅ passou |
| CT04 | `0` | ✅ passou | `0` | ✅ passou |
| CT05 | `0` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT06 | não executável (o leitor é criado dentro do método, sem como injetar a falha) | ⛔ não executável | `exceção EstoqueException` | ✅ passou |
| CT07 | `exceção ArrayIndexOutOfBoundsException` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT08 | `exceção NumberFormatException` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT09 | `0` | ❌ falhou | `exceção IllegalArgumentException` | ✅ passou |
| CT10 | `5` | ✅ passou | `5` | ✅ passou |
| CT11 | `-5` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT12 | `crescimento de descritores = 300` | ❌ falhou | `crescimento de descritores = 0` | ✅ passou |
| CT13 | `retorno=true; movimentacoes.txt=""; ultima=A001` | ❌ falhou | `retorno=true; movimentacoes.txt="A001;3\n"; ultima=A001` | ✅ passou |
| CT14 | `saida=true; B002=25; A001=10` | ❌ falhou | `saida=true; B002=22; A001=10` | ✅ passou |
| CT15 | `retorno=false; ultima=""; movimentacoes.txt=<inexistente>` | ✅ passou | `retorno=false; ultima=""; movimentacoes.txt=<inexistente>` | ✅ passou |
| CT16 | `true` | ✅ passou | `true` | ✅ passou |
| CT17 | `true` | ❌ falhou | `exceção IllegalArgumentException` | ✅ passou |
| CT18 | `true` | ❌ falhou | `exceção IllegalArgumentException` | ✅ passou |
| CT19 | `false` | ❌ falhou | `exceção IllegalArgumentException` | ✅ passou |
| CT20 | `false` | ❌ falhou | `exceção IllegalArgumentException` | ✅ passou |
| CT21 | `false` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT22 | `false` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT23 | `false` | ❌ falhou | `exceção EstoqueException` | ✅ passou |
| CT24 | `primeira=true; segunda=true` | ❌ falhou | `primeira=true; segunda=false` | ✅ passou |

**Original: 7 passaram, 16 falharam, 1 não executável · Revisado: 24 passaram.**

**Caminhos difíceis de induzir e estratégias**

| Caminho | Estratégia |
|---|---|
| C3 (`IOException` em `readLine`) | *Test double*: no revisado, `abrirLeitor()` é sobrescrito nos testes para devolver um leitor que falha (`CT06`). No original não dá (caminho fixo dentro do método), por isso é "não executável"; foi comprovado só na cópia instrumentada. |
| S4 (`IOException` no `write`) | Link para `/dev/full` (disco cheio simulado, Linux) — `CT22`. Alternativas: partição minúscula ou `Writer` falso. |
| S3 (`IOException` ao abrir o log) | Criar um **diretório** com o nome do arquivo — `CT21`. |
| Corrida (EST-15) | Exigiria várias *threads*; **não foi testado** (ver Limitações). |

## 8. Correções e comparação antes/depois

| Problema | Correção no `revisado/` | Teste |
|---|---|---|
| Leitor não fechado (EST-01) | `try-with-resources` | `CT12` |
| `catch` vazio, retorno 0 ambíguo (EST-02/06) | lança `EstoqueException` com a causa; `0` = produto não cadastrado | `CT05`, `CT06`, `CT23` |
| Linha inválida (EST-03/04/07) | valida colunas, número e negativo, com nº da linha | `CT07`, `CT08`, `CT11` |
| Código inválido (EST-05/16) | rejeita nulo, vazio, `;` e quebra de linha | `CT09`, `CT19`, `CT20` |
| Quantidade ≤ 0 (EST-14) | `IllegalArgumentException` | `CT17`, `CT18` |
| `FileWriter` sem flush (EST-11) | `Files.write(..., APPEND)` (abre, grava e fecha) | `CT13` |
| Erro de gravação engolido (EST-12) | vira `EstoqueException`; `false` só = saldo insuficiente | `CT21`, `CT22` |
| Saldo não baixa (EST-13) | atualiza o CSV via arquivo temporário + `move` atômico | `CT14`, `CT24` |
| Estado e testabilidade (EST-09/18/22) | caminhos no construtor, UTF-8, `ultimaMovimentacao` só após sucesso, `abrirLeitor()` substituível | `CT06`, `CT13` |
| Corrida na mesma JVM (EST-15) | métodos `synchronized` | não testado |

Sem capturas vazias: o único `catch` que não relança (`removerTemporario`) usa `addSuppressed`. **Mudança de contrato:** os métodos públicos passam a declarar `throws EstoqueException`.

| Aspecto | Original | Revisado |
|---|---|---|
| Segurança | aceita `;`/quebra de linha e quantidade ≤ 0 | valida antes de qualquer E/S |
| Confiabilidade | perde o registro, vaza arquivos, saldo não baixa | grava e fecha; baixa o saldo de forma atômica |
| Tratamento de erros | `catch` vazios; retorno ambíguo | `EstoqueException` com causa; `false` só = saldo insuficiente |
| Legibilidade | métodos longos, sem documentação | Javadoc e métodos pequenos |
| Testes | 7 ✅ · 16 ❌ · 1 ⛔ | 24 ✅ |

**Complexidade ciclomática** (regra simplificada `1 + if + while/for + && + || + catch`, aplicada às duas versões): `consultarQuantidade` **4 → 5** (+1 pela linha em branco) e `registrarSaida` **3 → 3**; os auxiliares novos têm V(G) entre 2 e 4. A complexidade não caiu, mas as decisões novas são validações e tratamento de erro que antes não existiam.

## 9. Limitações

- **Concorrência:** `synchronized` só protege uma JVM; vários processos exigiriam `FileLock`. Não testado.
- **Sem transação entre os dois arquivos:** se o log for gravado e a baixa do saldo falhar, ficam inconsistentes; só a falha mais provável (gravar o log) não altera nada. Essa falha não tem teste próprio.
- **`CT12` e `CT22`** dependem de Linux; **C3** não é executável no original.
- Assume UTF-8 e CSV simples (separador `;`, sem aspas); BOM no início seria lido como parte do primeiro código.
- Não foi usada ferramenta de cobertura (JaCoCo); a cobertura dos caminhos foi comprovada por *trace*.

## 10. Conclusão e referências

O original funciona no caminho feliz da consulta, mas perde o registro da saída, nunca baixa o saldo, vaza arquivos e esconde falhas em `catch` vazios. Com V(G) = 5 e 4, foram obtidos 9 caminhos básicos (C1–C5, S1–S4) e todos foram exercitados (C3 só com *test double*). A versão revisada corrige os defeitos de maior risco e passa em todos os 24 casos.

