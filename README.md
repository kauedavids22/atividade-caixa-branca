# Atividade de Caixa Branca — Estoque por arquivo CSV

**Disciplina:** UX/UI  
**Cenário:** 2 — Estoque por arquivo CSV  
**Linguagem:** Java  
**Modalidade:** Individual

## 1. Introdução e objetivo

Esta atividade analisa a classe legada `EstoqueArquivo`, responsável pela consulta de estoque e pelo registro de saídas em arquivos de texto. O objetivo é identificar problemas de qualidade e segurança por análise estática, representar o fluxo de controle dos métodos principais, calcular sua complexidade ciclomática, planejar caminhos independentes, executar testes reproduzíveis e comparar a implementação original com a revisada.

O método `consultarQuantidade(String codigo)` procura o produto no arquivo `estoque.csv`. O método `registrarSaida(String codigo, int quantidade)` chama a consulta e, quando `quantidade <= disponivel`, tenta acrescentar uma linha ao arquivo `movimentacoes.txt`. O getter `getUltimaMovimentacao()` apenas consulta o estado da última operação e não exige grafo. No legado, a consulta não considera as saídas anteriores e os erros de I/O são ignorados.

## 2. Estrutura e instruções de execução

```text
atividade-caixa-branca/
├── original/
│   └── EstoqueArquivo.java
├── revisado/
│   ├── ArquivoInvalidoException.java
│   ├── ArquivosEmDisco.java
│   ├── ArquivosEstoque.java
│   ├── EstoqueArquivo.java
│   └── ResultadoSaida.java
├── testes/
│   ├── ExecutaOriginal.java
│   └── ExecutaRevisadoComplementar.java
├── diagramas/
│   ├── grafo_consultarQuantidade.dot
│   ├── grafo_consultarQuantidade.png
│   ├── grafo_registrarSaida.dot
│   └── grafo_registrarSaida.png
├── evidencias/
│   ├── original/
│   └── revisado-complementar/
├── PLANO_DE_TESTE.xlsx
└── README.md
```

A estrutura inclui o executor complementar e seus logs, que devem ser adicionados ao repositório junto deste relatório. Caso existam outros executores ou evidências da versão revisada, podem ser mantidos separadamente. A pasta `build/` é gerada na compilação e não precisa ser versionada.

### 2.1. Pré-requisitos

- JDK 21 ou superior (com `java` e `javac` disponíveis no terminal).
- Git para versionamento; Graphviz somente se for necessário regenerar as imagens.
- Executar os comandos na raiz do repositório. Não são necessários Maven, banco de dados ou dependências externas.

```powershell
java -version
javac -version
```

### 2.2. Executar o original

```powershell
javac -encoding UTF-8 -d build/original original/EstoqueArquivo.java testes/ExecutaOriginal.java
java -cp build/original ExecutaOriginal
```

O executor cria um diretório temporário e uma JVM separada por caso, prepara os arquivos de entrada, executa as operações e grava os resultados em `evidencias/original/`. O estado de `movimentacoes.txt` também é registrado após o encerramento de cada JVM. A execução sobrescreve os logs de mesmo nome; preserve uma cópia se desejar manter evidências de ambientes distintos.

### 2.3. Executar a versão revisada

No PowerShell, a partir da raiz:

```powershell
$fontes = (Get-ChildItem revisado -Filter *.java).FullName
javac -encoding UTF-8 -d build/revisado $fontes testes/ExecutaRevisadoComplementar.java
java -cp build/revisado ExecutaRevisadoComplementar
```

Em Linux/macOS:

```bash
javac -encoding UTF-8 -d build/revisado revisado/*.java testes/ExecutaRevisadoComplementar.java
java -cp build/revisado ExecutaRevisadoComplementar
```

O executor complementar utiliza arquivos temporários reais e dois test doubles para as falhas de I/O. Os resultados são salvos em `evidencias/revisado-complementar/`. A versão revisada é uma classe de serviço, não possui `main` próprio; sua execução é demonstrada por meio desse programa de testes. Os diretórios de compilação são separados para evitar confusão entre as duas implementações.

### 2.4. Formato dos arquivos

Exemplo de `estoque.csv` (sem cabeçalho):

```csv
A001;10
B002;0
C003;5
```

Exemplo de `movimentacoes.txt` após uma saída de 3 unidades de A001:

```text
A001;3
```

Na revisão, o estoque inicial permanece intacto. O saldo disponível de A001 será 7, calculado descontando as saídas válidas registradas. Os arquivos reais da revisão utilizam UTF-8.

## 3. Etapa 1 — Análise estática

A análise detalhada está na aba **CAIXA BRANCA (ESTÁTICO)** da planilha [PLANO_DE_TESTE.xlsx](PLANO_DE_TESTE.xlsx). O modelo preenchido possui 22 itens de verificação, dos quais 17 apontam não conformidades. As classificações registradas na planilha recebida são 1 crítica, 5 altas, 6 médias e 5 baixas. O status SIM/NÃO é interpretado como conformidade/não conformidade, e não como resposta literal a perguntas formuladas negativamente.

As referências de linhas a seguir utilizam o código-base com o comentário introdutório restaurado (conforme imagem do professor).

| Item da planilha | Localização | Ocorrência e risco | Severidade registrada | Recomendação |
|---|---|---|---|---|
| 1.1 | Classe e métodos L6–46 | Documentação insuficiente do contrato | Baixa | Javadoc para entradas, retornos e exceções |
| 7.1 | L13, L32 | Caminhos fixos; dependência do diretório de execução | Média | Receber caminhos pelo construtor |
| 7.2 | L13–21, L29–33 | Regra de negócio misturada ao acesso a arquivos | Média | Interface e injeção de dependência |
| 8.1 | L22–24, L36–38 | Capturas vazias ocultam falhas | Alta | Propagar exceções identificáveis |
| 8.2 | L16–18 | CSV inválido pode causar exceções não tratadas | Alta | Validar estrutura e conversão |
| 9.1 | L32–35 | Writer não fechado; sucesso sem gravação comprovada | Crítica | `try-with-resources` e retorno após fechamento |
| 9.2 | L13–21 | Reader não fechado; vazamento de recursos | Média | `try-with-resources` |
| 10.1 | L11, L25 | Zero representa ausência, saldo zero ou erro | Alta | `OptionalInt` e exceções |
| 10.2 | L8, L34 | Estado pode indicar saída não gravada | Baixa | Atualizar após fechamento; `Optional` |
| 10.3 | L30 | Aceita quantidade zero e negativa | Alta | Exigir quantidade positiva |
| 10.4 | L28–40 | `false` confunde recusa e falha de I/O | Média | Enum e exceções |
| 10.5 | L28–33 | Código inválido pode ser aceito com quantidade não positiva | Média | Validar nulo, vazio e branco |
| 11.1 | L29–30 | Saldo não considera saídas anteriores | Alta | Descontar histórico |
| 11.2 | L29–33 | Consulta e gravação sem sincronização | Média | Sincronizar e documentar limites |
| 11.3 | L33 | Caracteres especiais podem alterar o formato do histórico | Baixa | Validar delimitadores e usar UTF-8 |
| 12.1 | L28–40 | Concentração de responsabilidades | Baixa | Extrair operações e persistência |
| 12.2 | L15–21 | Busca sequencial; pior caso percorre todo o arquivo | Baixa | Indexação se o volume exigir |

A nomenclatura é significativa, não há variável local utilizada sem inicialização e o laço termina no fim do arquivo ou no `break`. O uso de `colunas[0].equals(codigo)` não lança `NullPointerException` apenas porque `codigo` é nulo; ainda assim, a entrada não é validada. A revisão estática identifica riscos potenciais; os testes a seguir demonstram quais comportamentos foram efetivamente observados.

## 4. Etapa 2 — Grafos de fluxo de controle

Os dois grafos foram elaborados sobre o **código original**, sem incorporar as correções da versão revisada. Os arquivos-fonte Graphviz (`.dot`) e suas imagens estão em `diagramas/`.

### 4.1. Convenções

- Cada nó representa um comando, bloco sequencial, decisão, retorno ou saída. O primeiro nó acumula a função de entrada; não há nó de entrada separado. Em `consultarQuantidade`, o retorno também funciona como saída; em `registrarSaida` existe um nó de saída comum explícito.
- Arestas contínuas representam o fluxo normal; tracejadas vermelhas, desvios para `catch (IOException)`.
- O `while` possui saídas para linha válida, fim do arquivo e falha em `readLine()`. O `break` possui aresta direta para o retorno.
- Operações de abertura, leitura e escrita com possibilidade de `IOException` recebem arestas excepcionais individuais. O `catch` recebe essas arestas e continua conforme o código original.
- Os grafos são intraprocedurais: a chamada de consulta no registro é um nó único. Exceções não capturadas, como `ArrayIndexOutOfBoundsException` e `NumberFormatException`, são discutidas e testadas separadamente, mas não integram a topologia escolhida. Não há `switch` nos dois métodos originais; o `switch` do executor não participa do cálculo.
- Portanto, os valores de V(G) dependem da convenção adotada e não representam todos os possíveis fluxos excepcionais da JVM.

### 4.2. Grafo de `consultarQuantidade()`

![Grafo de fluxo de controle de consultarQuantidade](diagramas/grafo_consultarQuantidade.png)

[Arquivo-fonte DOT](diagramas/grafo_consultarQuantidade.dot)

| Nó | Comando / função |
|---|---|
| 1 | Entrada e inicialização de quantidade = 0 |
| 2 | Abertura do FileReader / BufferedReader |
| 3 | Leitura e condição do while |
| 4 | Separação das colunas com split |
| 5 | Comparação do código |
| 6 | Conversão da quantidade |
| 7 | break |
| 8 | catch de IOException |
| 9 | return quantidade / saída |

**Arestas (12):** `1→2`, `2→3`, `2→8`, `3→4`, `3→8`, `3→9`, `4→5`, `5→6`, `5→3`, `6→7`, `7→9`, `8→9`.

### 4.3. Grafo de `registrarSaida()`

![Grafo de fluxo de controle de registrarSaida](diagramas/grafo_registrarSaida.png)

[Arquivo-fonte DOT](diagramas/grafo_registrarSaida.dot)

| Nó | Comando / função |
|---|---|
| 1 | Entrada e consulta do saldo |
| 2 | Condição quantidade <= disponivel |
| 3 | Abertura do FileWriter |
| 4 | escrita.write(...) |
| 5 | Atualização de ultimaMovimentacao |
| 6 | return true |
| 7 | catch de IOException |
| 8 | return false |
| 9 | Saída comum |

**Arestas (11):** `1→2`, `2→3`, `2→8`, `3→4`, `3→7`, `4→5`, `4→7`, `5→6`, `6→9`, `7→8`, `8→9`.

## 5. Complexidade ciclomática

A fórmula utilizada é **V(G) = E − N + 2P**, onde E é o número de arestas, N é o número de nós e P é o número de componentes conectados (1 em cada grafo).

| Método | N | E | P | Cálculo | V(G) |
|---|---:|---:|---:|---|---:|
| consultarQuantidade | 9 | 12 | 1 | 12 − 9 + 2 | **5** |
| registrarSaida | 9 | 11 | 1 | 11 − 9 + 2 | **4** |

**Verificação alternativa por ramificações:** em grafos com uma saída, a complexidade é 1 mais a soma de `(grau de saída − 1)` dos nós com mais de uma aresta de saída.

- Consulta: nó 2 possui duas saídas (+1), nó 3 possui três (+2), nó 5 possui duas (+1). Resultado: 1 + 1 + 2 + 1 = **5**.
- Registro: nós 2, 3 e 4 possuem duas saídas cada (+1 cada). Resultado: 1 + 1 + 1 + 1 = **4**.

A verificação contabiliza as decisões explícitas e os desvios excepcionais de I/O modelados, sem contar `catch`, `break` ou `return` como decisões adicionais por si só. Os valores referem-se apenas ao original.

## 6. Caminhos básicos independentes

### 6.1. `consultarQuantidade()` — cinco caminhos

| ID | Sequência de nós | Condição de execução | Caso associado |
|---|---|---|---|
| P1 | 1→2→3→4→5→6→7→9 | Primeira linha corresponde ao código; conversão válida | CQ01 |
| P2 | 1→2→3→4→5→3→9 | Linha não corresponde; próxima leitura encontra EOF | CQ04 (variante com três iterações) |
| P3 | 1→2→3→9 | Arquivo vazio | CQ05 |
| P4 | 1→2→8→9 | IOException durante abertura | CQ06 |
| P5 | 1→2→3→8→9 | IOException durante readLine | CQ07 (não executado no original) |

A base é independente porque, na ordem P1, P3, P2, P4 e P5, cada caminho acrescenta uma aresta ainda não usada: por exemplo, `3→9` (P3), `5→3` (P2), `2→8` (P4) e `3→8` (P5). CQ04 percorre a mesma ramificação de repetição três vezes antes de terminar; não é a sequência literal de uma única iteração, mas exercita as mesmas arestas. CQ02 e CQ10 exercitam combinações do laço com busca bem-sucedida. O conjunto não pretende enumerar todas as possíveis iterações.

### 6.2. `registrarSaida()` — quatro caminhos

| ID | Sequência de nós | Condição de execução | Caso associado |
|---|---|---|---|
| Q1 | 1→2→3→4→5→6→9 | Saldo permite saída; abertura e write retornam normalmente | RS01, RS02 |
| Q2 | 1→2→8→9 | Quantidade maior que disponível | RS03, RS04 |
| Q3 | 1→2→3→7→8→9 | IOException na abertura do FileWriter | RS08 |
| Q4 | 1→2→3→4→7→8→9 | IOException em write após abertura bem-sucedida | RS09 (não executado no original) |

Q2, Q3 e Q4 introduzem, respectivamente, `2→8`, `3→7` e `4→7`, ausentes dos caminhos anteriores. O conjunto tem quatro caminhos independentes, de acordo com V(G).

## 7. Planejamento, execução e evidências dos testes

A matriz usa os IDs do executor original. As entradas foram extraídas de `testes/ExecutaOriginal.java`. As situações do original são as das evidências enviadas, geradas em Windows 10 com Java 25.0.4.1 conforme `resumo.txt`, e foram reproduzidas neste levantamento em Linux com OpenJDK 21.0.12.1: as 22 classificações coincidiram. O original enviado para essa reexecução não continha o comentário introdutório; sua lógica é a mesma da versão com o comentário restaurado. O executor complementar foi criado separadamente para a revisão e executado em Linux com OpenJDK 21.0.12.1 sobre os cinco arquivos revisados recebidos, sem aplicar alterações ao código.

**Legenda das pré-condições:** E1 = `estoque.csv` com as linhas `A001;10`, `B002;0`, `C003;5`; salvo indicação contrária, `movimentacoes.txt` não existe, cada caso começa com uma instância nova e ambiente isolado. CQ = consulta; RS = registro. As referências P/Q são exclusivamente aos grafos do original. A exceção fora do grafo é indicada como tal, sem alegar cobertura de uma aresta inexistente.

### 7.1. Matriz do original

| ID | Método / entrada | Pré-condição | Caminho(s) | Esperado | Observado | Situação | Evidência |
|---|---|---|---|---|---|---|---|
| CQ01 | Consulta: `A001` | E1 | P1 | retorna 10 | retornou 10 | Passou | [CQ01](evidencias/original/CQ01.txt) |
| CQ02 | Consulta: `C003` | E1 | P1 + repetição 2× | retorna 5 | retornou 5 | Passou | [CQ02](evidencias/original/CQ02.txt) |
| CQ03 | Consulta: `B002` | E1 | P1 + repetição 1× | retorna 0 | retornou 0 | Passou | [CQ03](evidencias/original/CQ03.txt) |
| CQ04 | Consulta: `Z999` | E1 | P2 (3 iterações) | retorna 0 | retornou 0 | Passou | [CQ04](evidencias/original/CQ04.txt) |
| CQ05 | Consulta: `A001` | CSV vazio | P3 | retorna 0 (arquivo vazio) | retornou 0 | Passou | [CQ05](evidencias/original/CQ05.txt) |
| CQ06 | Consulta: `A001` | CSV ausente | P4 | Falha sinalizada (excecao ou erro explicito), sem retornar 0 silencioso | retornou 0 (estoque.csv nao existe) | Falhou | [CQ06](evidencias/original/CQ06.txt) |
| CQ07 | Consulta: `A001` | Falha em readLine após abertura; simulação necessária | P5 planejado | Falha de leitura sinalizada | nao executado | Não executado | [CQ07](evidencias/original/CQ07.txt) |
| CQ08 | Consulta: `D004` | CSV: D004 | P1 até nó 6; exceção fora do grafo | Erro tratado de forma controlada (sem ArrayIndexOutOfBoundsException nem NumberFormatException vazando do metodo) | lancou java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1 | Falhou | [CQ08](evidencias/original/CQ08.txt) |
| CQ09 | Consulta: `E005` | CSV: E005;abc | P1 até nó 6; exceção fora do grafo | Erro tratado de forma controlada (sem ArrayIndexOutOfBoundsException nem NumberFormatException vazando do metodo) | lancou java.lang.NumberFormatException: For input string: "abc" | Falhou | [CQ09](evidencias/original/CQ09.txt) |
| CQ10 | Consulta: `A001` | CSV: LIXO / A001;10 | P1 + repetição 1× | retorna 10 (linha malformada que nao coincide e ignorada) | retornou 10 | Passou | [CQ10](evidencias/original/CQ10.txt) |
| CQ11 | Consulta: `null` | E1 | P2 (3 iterações) | Entrada nula rejeitada (excecao ou erro explicito) | retornou 0 | Falhou | [CQ11](evidencias/original/CQ11.txt) |
| RS01 | Registro: `A001, 3` | E1 | P1 + Q1 | retorna true; movimentacoes.txt contem A001;3; getUltimaMovimentacao() = A001 | retornou true; movimentacoes.txt (lido na mesma JVM) = []; getUltimaMovimentacao() = A001 | Falhou | [RS01](evidencias/original/RS01.txt) |
| RS02 | Registro: `A001, 10` | E1 | P1 + Q1 | retorna true; movimentacoes.txt contem A001;10 | retornou true; movimentacoes.txt (lido na mesma JVM) = [] | Falhou | [RS02](evidencias/original/RS02.txt) |
| RS03 | Registro: `A001, 11` | E1 | P1 + Q2 | retorna false; nada gravado | retornou false; movimentacoes.txt = arquivo nao existe | Passou | [RS03](evidencias/original/RS03.txt) |
| RS04 | Registro: `Z999, 1` | E1 | P2 (3 iterações) + Q2 | retorna false | retornou false | Passou | [RS04](evidencias/original/RS04.txt) |
| RS05 | Registro: `A001, 0` | E1 | P1 + Q1 | Entrada invalida rejeitada (retorno false ou excecao) | retornou true | Falhou | [RS05](evidencias/original/RS05.txt) |
| RS06 | Registro: `A001, -5` | E1 | P1 + Q1 | Entrada invalida rejeitada (retorno false ou excecao) | retornou true | Falhou | [RS06](evidencias/original/RS06.txt) |
| RS07 | Registro: `null, 0` | E1 | P2 (3 iterações) + Q1 | Entrada invalida rejeitada (retorno false ou excecao) | retornou true | Falhou | [RS07](evidencias/original/RS07.txt) |
| RS08 | Registro: `A001, 3` | E1; movimentacoes.txt é diretório | P1 + Q3 | Falha de I/O sinalizada (excecao), distinguivel de saldo insuficiente | retornou false (movimentacoes.txt e uma pasta) | Falhou | [RS08](evidencias/original/RS08.txt) |
| RS09 | Registro: `A001, 3` | E1; falha em write após abertura | P1 + Q4 planejados | Falha de escrita sinalizada | nao executado | Não executado | [RS09](evidencias/original/RS09.txt) |
| RS10 | Registro: `A001, 1` | CSV ausente | P4 + Q2 | Erro de leitura sinalizado (excecao), distinguivel de saldo insuficiente | retornou false (estoque.csv nao existe) | Falhou | [RS10](evidencias/original/RS10.txt) |
| RS11 | Registro: `A001, 6; A001, 6` | E1; duas chamadas na mesma instância | P1 + Q1 em ambas | 1a chamada true; 2a chamada false (saldo restante 4) | 1a chamada retornou true; 2a chamada retornou true | Falhou | [RS11](evidencias/original/RS11.txt) |

### 7.2. Matriz da versão revisada — execução complementar

As entradas e pré-condições são as mesmas da matriz anterior, exceto que CQ07 e RS09 usam test doubles no lugar de arquivos reais. Os resultados esperados foram adaptados ao novo contrato (`OptionalInt`, `ResultadoSaida` e exceções específicas). As referências aos IDs P/Q da matriz anterior não são uma alegação de cobertura estrutural do código revisado.

| ID | Esperado na revisão | Observado | Situação | Evidência |
|---|---|---|---|---|
| CQ01 | 10 | 10 | Passou | [CQ01](evidencias/revisado-complementar/CQ01.txt) |
| CQ02 | 5 | 5 | Passou | [CQ02](evidencias/revisado-complementar/CQ02.txt) |
| CQ03 | 0 | 0 | Passou | [CQ03](evidencias/revisado-complementar/CQ03.txt) |
| CQ04 | ausente | ausente | Passou | [CQ04](evidencias/revisado-complementar/CQ04.txt) |
| CQ05 | ausente | ausente | Passou | [CQ05](evidencias/revisado-complementar/CQ05.txt) |
| CQ06 | NoSuchFileException | NoSuchFileException: estoque.csv | Passou | [CQ06](evidencias/revisado-complementar/CQ06.txt) |
| CQ07 | IOException em readLine | IOException: falha simulada em readLine | Passou | [CQ07](evidencias/revisado-complementar/CQ07.txt) |
| CQ08 | ArquivoInvalidoException | ArquivoInvalidoException: estoque.csv, linha 1: faltam colunas (esperado codigo;quantidade). | Passou | [CQ08](evidencias/revisado-complementar/CQ08.txt) |
| CQ09 | ArquivoInvalidoException | ArquivoInvalidoException: estoque.csv, linha 1: quantidade não numérica: 'abc'. | Passou | [CQ09](evidencias/revisado-complementar/CQ09.txt) |
| CQ10 | 10 | 10 | Passou | [CQ10](evidencias/revisado-complementar/CQ10.txt) |
| CQ11 | IllegalArgumentException | IllegalArgumentException: O código não pode ser nulo nem vazio. | Passou | [CQ11](evidencias/revisado-complementar/CQ11.txt) |
| RS01 | REGISTRADA; histórico A001;3; saldo 7; última A001 | REGISTRADA; histórico [A001;3]; saldo 7; última Optional[A001] | Passou | [RS01](evidencias/revisado-complementar/RS01.txt) |
| RS02 | REGISTRADA; histórico A001;10; saldo 0; última A001 | REGISTRADA; histórico [A001;10]; saldo 0; última Optional[A001] | Passou | [RS02](evidencias/revisado-complementar/RS02.txt) |
| RS03 | SALDO_INSUFICIENTE; sem arquivo de movimentações | SALDO_INSUFICIENTE; sem arquivo=true | Passou | [RS03](evidencias/revisado-complementar/RS03.txt) |
| RS04 | CODIGO_INEXISTENTE; sem arquivo de movimentações | CODIGO_INEXISTENTE; sem arquivo=true | Passou | [RS04](evidencias/revisado-complementar/RS04.txt) |
| RS05 | IllegalArgumentException; sem arquivo | IllegalArgumentException: A quantidade deve ser maior que zero: 0; sem arquivo=true | Passou | [RS05](evidencias/revisado-complementar/RS05.txt) |
| RS06 | IllegalArgumentException; sem arquivo | IllegalArgumentException: A quantidade deve ser maior que zero: -5; sem arquivo=true | Passou | [RS06](evidencias/revisado-complementar/RS06.txt) |
| RS07 | IllegalArgumentException; sem arquivo | IllegalArgumentException: O código não pode ser nulo nem vazio.; sem arquivo=true | Passou | [RS07](evidencias/revisado-complementar/RS07.txt) |
| RS08 | IOException; última vazia | IOException: Is a directory; última=Optional.empty | Passou | [RS08](evidencias/revisado-complementar/RS08.txt) |
| RS09 | IOException em write; última vazia | IOException: falha simulada em write; write=true; última=Optional.empty | Passou | [RS09](evidencias/revisado-complementar/RS09.txt) |
| RS10 | NoSuchFileException; sem arquivo | NoSuchFileException: estoque.csv | Passou | [RS10](evidencias/revisado-complementar/RS10.txt) |
| RS11 | REGISTRADA; SALDO_INSUFICIENTE; saldo 4; apenas A001;6 | REGISTRADA; SALDO_INSUFICIENTE; saldo 4; histórico [A001;6] | Passou | [RS11](evidencias/revisado-complementar/RS11.txt) |

Os caminhos P5 e Q4 são difíceis de induzir deterministicamente no legado, que constrói os recursos diretamente. O CQ07 complementar injeta um `BufferedReader` cujo `readLine()` lança `IOException`. O RS09 complementar injeta um `Writer` que abre normalmente e lança `IOException` em `write()`, verificando também que a última movimentação não muda. No RS08, a revisão tenta ler o histórico antes de gravar: usar uma pasta no lugar do histórico pode produzir falha já na leitura, portanto esse caso demonstra sinalização de I/O, mas não prova isoladamente falha na abertura do writer revisado. Não se afirma que P5 e Q4 tenham sido executados no original.

### 7.3. Resumo dos resultados

| Resultado | Original | Revisado (complementar) |
|---|---:|---:|
| Planejados | 22 | 22 |
| Executados | 20 | 22 |
| Passaram | 8 | 22 |
| Falharam | 12 | 0 |
| Não executados | 2 | 0 |
| Aprovação entre executados | 40% | 100% |

- [Resumo original](evidencias/original/resumo.txt)
- [Resumo da revisão complementar](evidencias/revisado-complementar/resumo.txt)

O original exerce as ramificações associadas a quatro dos cinco caminhos da consulta e três dos quatro do registro. Trata-se de avaliação manual de caminhos, não de uma medição instrumentada de cobertura. Um teste pode falhar em sua asserção e ainda assim percorrer o caminho planejado. A aprovação dos 22 casos complementares não demonstra ausência de outros defeitos nem cobertura total da versão revisada.

## 8. Etapa 3 — Refatoração e comparação

A implementação original é mantida separada em `original/`. A revisão utiliza as seguintes classes:

| Arquivo | Responsabilidade |
|---|---|
| `EstoqueArquivo.java` | Regras de negócio, validação, cálculo de saldo e atualização de estado |
| `ArquivosEstoque.java` | Contrato de acesso aos arquivos, permitindo injeção de dependência |
| `ArquivosEmDisco.java` | Abertura de arquivos reais em UTF-8 e modo append para histórico |
| `ArquivoInvalidoException.java` | Exceção específica para registros relevantes inválidos |
| `ResultadoSaida.java` | Resultados de negócio distintos de falhas técnicas |

| Aspecto | Original | Revisado |
|---|---|---|
| Recursos externos | Reader e Writer ficam abertos | `try-with-resources` fecha recursos |
| Tratamento de falhas | IOException ignorada | IOException propagada; erros de formato contextualizados |
| Quantidade | Zero e negativos aceitos em certas condições | Saída exige quantidade maior que zero |
| Código de produto | Sem validação | Rejeita nulo, vazio e delimitadores internos; normaliza espaços |
| Consulta | Inteiro zero ambíguo | OptionalInt distingue produto ausente de saldo zero |
| Registro | boolean ambíguo | REGISTRADA, SALDO_INSUFICIENTE ou CODIGO_INEXISTENTE |
| Saldo | Não considera histórico | Estoque inicial menos saídas registradas |
| Estado | Atualizado antes de garantir fechamento do writer | Atualizado após fechamento bem-sucedido; Optional no getter |
| Organização | Persistência acoplada à regra de negócio | Interface, implementação de disco e métodos auxiliares |
| Concorrência | Sem sincronização | synchronized na mesma instância; não protege instâncias/processos distintos |
| Codificação | Charset padrão e quebra de linha fixa | UTF-8 e System.lineSeparator() |

RS01 e RS02 comprovam a gravação e a consulta do saldo após a saída. RS05–RS07 exercitam rejeição de entradas inválidas; CQ06, CQ08, CQ09 e RS10 demonstram sinalização de falhas. RS11 comprova que uma saída de 6 unidades deixa saldo 4 e impede outra retirada de 6 unidades. A revisão preserva a política do CQ10 de ignorar registros malformados de outros códigos.

As assinaturas públicas mudaram de `int` para `OptionalInt`, de `boolean` para `ResultadoSaida` e de `String` para `Optional<String>`; clientes existentes precisam ser adaptados. Essa mudança é intencional para eliminar ambiguidade e distinguir falhas de negócio de falhas de I/O.

### 8.1. Complexidade após a refatoração

Os valores formais apresentados neste trabalho (5 e 4) são exclusivos do código-base. A revisão distribui decisões em métodos auxiliares e introduz validações e verificações explícitas, portanto a complexidade pode mudar e não se presume uma redução. Para comparação ilustrativa, contando somente decisões explícitas dentro dos métodos públicos revisados, sem expandir chamadas nem modelar exceções implícitas, `consultarQuantidade()` tem um `if` (complexidade 2) e `registrarSaida()` tem três `if` (complexidade 4). Esses números não são diretamente comparáveis aos grafos formais do original, que incluem arestas de I/O; não se apresenta um novo V(G) formal sob a mesma convenção. A melhoria se concentra em previsibilidade, segurança e testabilidade, não em minimizar um número isolado.

## 9. Limitações e melhorias futuras

- O legado não teve execução controlada dos casos CQ07 e RS09. A revisão usa test doubles para esses cenários, sem depender de falha física do disco.
- A sincronização não protege diferentes instâncias ou processos que compartilhem arquivos. Uma solução futura pode usar bloqueio compartilhado ou armazenamento transacional.
- A gravação em modo append não é uma transação atômica: uma falha durante a escrita ou fechamento pode deixar um registro parcial. Fechamento bem-sucedido não garante persistência física contra falha de energia.
- A revisão valida registros correspondentes ao código consultado, não a integridade de todo o CSV; aceita colunas adicionais (`colunas.length < 2`) e usa o primeiro registro de estoque correspondente. A política pode ser endurecida para exigir exatamente duas colunas e detectar duplicidades.
- A validação aplica `trim()` antes de verificar quebras de linha, aceitando quebras nas extremidades após normalização; isso diverge da documentação de rejeição. Recomenda-se verificar os caracteres antes do trim.
- A soma de saídas utiliza `int` sem proteção contra overflow; históricos inconsistentes também podem produzir saldo negativo. Recomenda-se utilizar `Math.addExact` ou tipo mais amplo com validação de limites e consistência.
- As buscas sequenciais e a releitura do histórico aumentam o custo com arquivos grandes. Indexação, persistência estruturada e auditoria com data/hora são melhorias futuras. A versão revisada ainda não registra data/hora.
- RS07 combina código nulo e quantidade zero; um caso adicional com código nulo e quantidade positiva isolaria a causa. O executor original usa alguns critérios amplos de exceção; o complementar verifica tipos específicos.
- Os grafos excluem exceções não capturadas e o cálculo não foi repetido formalmente para a versão revisada. Não houve instrumentação automática de cobertura, teste de concorrência ou ensaio de durabilidade física.

## 10. Conclusão

A inspeção e os testes evidenciaram problemas de fechamento de arquivos, tratamento de exceções, validação de entradas, consistência do saldo e clareza dos retornos no código legado. Os grafos permitiram identificar cinco caminhos básicos para a consulta e quatro para o registro, conforme a convenção de I/O adotada.

A refatoração separou regras de negócio do acesso a arquivos, tornou as falhas explícitas e passou a considerar o histórico de saídas no saldo. Nos casos executados, o original apresentou 12 falhas, enquanto a revisão complementar passou nos 22 casos planejados, incluindo simulações de leitura e escrita. Os resultados sustentam a melhoria dos comportamentos avaliados, sem excluir a necessidade de tratar as limitações remanescentes.

## 11. Referências

- Enunciado da atividade e código-base do Cenário 2, fornecidos pelo professor.
- [Planilha de análise estática](PLANO_DE_TESTE.xlsx), [código original](original/EstoqueArquivo.java) e [código revisado](revisado/EstoqueArquivo.java).
- [Executor original](testes/ExecutaOriginal.java) e [executor revisado complementar](testes/ExecutaRevisadoComplementar.java).
- [Grafos DOT e imagens](diagramas/) e [evidências de execução](evidencias/).

Não foram utilizadas fontes externas na elaboração dos cálculos e dos resultados deste relatório.
