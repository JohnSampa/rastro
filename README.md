# Rastro · a comissão com prova

Protótipo para o **Desafio de Inovação YouShop**. O Rastro é um agente que investiga por que a comissão de um creator não apareceu. Ele refaz a cadeia da venda e responde com a evidência de cada etapa. Quando não consegue provar, ele não chuta: monta um dossiê e passa o caso para uma pessoa.

**Demonstração:** https://johnsampa.github.io/rastro/ (dados fictícios)

> Este projeto não é um produto da YouShop e não usa dados reais. Creators, pedidos e valores são fictícios.

## O problema

Quando a comissão some, atrasa ou é cancelada, o creator só sabe dizer “vendi e não caiu”. Para responder, o atendimento precisa conferir clique, pedido, pagamento, reembolso, prazo de garantia e saque em lugares diferentes. Um chatbot de FAQ responde “o prazo é de X dias”. O Rastro responde sobre **aquela venda**: “o pedido do dia 12 foi reembolsado no dia 15, por isso a comissão foi cancelada”, e mostra os registros que comprovam isso.

## Como funciona

```
creator ──► agente de IA (Claude ou outro cliente MCP)
                 │  entende o relato e escolhe as ferramentas
                 ▼
          servidor MCP do Rastro (Java 21 + Spring Boot + Spring AI)
                 │  ferramentas somente leitura
                 ▼
   cliques → pedidos → pagamentos → reembolsos → garantia → saques
```

Cada etapa volta com `status` (OK, PENDENTE, FALHOU, SEM_EVIDENCIA, NAO_SE_APLICA), `evidencia` (qual registro comprova) e `origem` (de onde veio o dado). A IA explica, mas o status da comissão é calculado por regras determinísticas no `RastroService`, não pelo modelo.

### Ferramentas (tools) MCP

| Tool | O que faz |
|---|---|
| `vendasDoCreator` | Vendas atribuídas ao link do creator no período, com o status da comissão e o e-mail do comprador mascarado |
| `rastrearComissao` | Refaz a cadeia de um pedido: link → pedido → pagamento → estorno → liberação → saque, com evidência e origem |
| `saldoDoCreator` | Disponível, em garantia, aguardando pagamento, cancelado por reembolso e já sacado |
| `abrirDossie` | Quando falta evidência: o que já foi verificado, o que falta e a mensagem para o creator |

### Regras de segurança

- **Somente leitura:** nenhuma ferramenta aprova saque, altera comissão ou mexe em pagamento.
- **Cada creator vê só o que é dele:** pedido de outro creator e pedido inexistente dão a mesma resposta (“não comprovado”), para não vazar dados.
- **E-mail do comprador mascarado** (`j***@email.com`).
- **Sem prova, não afirma:** se `comprovado = false`, as instruções do servidor mandam o agente usar `abrirDossie` em vez de inventar um motivo.

## Casos de demonstração (creator ANA)

| Pedido | Situação | O que o Rastro mostra |
|---|---|---|
| RS-1043 | Reembolso dentro da garantia | Comissão cancelada, com data do reembolso |
| RS-1050 | Boleto não compensado | Aguardando pagamento |
| RS-1047 | Aprovado há menos de 7 dias | Em garantia até 01/12 |
| RS-1031 | Liberado e sacado | Pago no saque SQ-12 |
| RS-1049 | Pedido sem clique do link da Ana | Não comprovado → dossiê para uma pessoa |

O “agora” do protótipo é fixo em 29/11/2026 12h00 (`rastro.agora` no `application.yml`), para os casos darem sempre o mesmo resultado.

## Como rodar

Requisitos: Java 21.

```bash
./mvnw test                 # 13 testes: regras dos casos + protocolo MCP ponta a ponta
./mvnw spring-boot:run      # sobe em http://localhost:8080
```

- Servidor MCP: `http://localhost:8080/mcp` (Streamable HTTP). Funciona com qualquer cliente MCP, como o Claude.
- API REST com as mesmas consultas, para testar sem cliente MCP:
  - `GET /api/creators/ANA/vendas?dias=30`
  - `GET /api/creators/ANA/pedidos/RS-1043/rastreio`
  - `GET /api/creators/ANA/saldo`
  - `POST /api/creators/ANA/dossies` com `{"relato": "...", "pedido": "RS-1049"}`

Com Docker:

```bash
docker build -t rastro .
docker run -p 8080:8080 rastro
```

### A página de demonstração

A pasta `docs/` é publicada pelo GitHub Pages. O `scripts/gerar-demo.sh` sobe o servidor, chama a API e salva os resultados reais das ferramentas em `docs/dados.json`, que a página lê. Assim a demonstração funciona sem servidor no ar. O texto da resposta na página é montado a partir desses resultados; no uso real, quem escreve é o modelo conectado ao servidor MCP.

## Limites

- Dados fictícios em memória. Numa plataforma real, as ferramentas leriam as bases de cliques, pedidos, pagamentos e carteira.
- A regra de atribuição aqui é simples (pedido ligado a um clique). Regras reais (cupom, último clique, janela de cookie) precisariam vir da plataforma.
- O dossiê não é gravado: a ferramenta só o monta.

## Stack

Java 21 · Spring Boot 4.1 · Spring AI 2.0 (MCP Server, Streamable HTTP) · JUnit 5 · Docker · GitHub Actions · GitHub Pages

## Como usei IA

A ideia, o problema e as regras do Rastro (o que é evidência, quando encaminhar para uma pessoa, o que o creator pode ver) são minhas e saíram da minha experiência com o servidor MCP que desenvolvi no estágio e com o suporte N1/N2. Usei o Claude Code como par de programação para escrever boa parte do código, dos testes e da página, revisando e ajustando o resultado. A base técnica é a mesma do meu projeto [CreatorPay MCP](https://github.com/JohnSampa/creatorpay-mcp).

## Autor

Jonathan Sampaio · [github.com/JohnSampa](https://github.com/JohnSampa) · [portfólio](https://jonatas-sampaio-potifolio.vercel.app/)
