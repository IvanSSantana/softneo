# SoftNeo ERP

Sistema ERP web para **gestão comercial e de estoque**: cadastro de produtos, pessoas (clientes, vendedores e pessoas jurídicas), filiais, registro de compras e vendas com baixa/entrada automática de estoque, indicadores financeiros e exportação para Excel.

O projeto é dividido em duas partes independentes que se comunicam por uma API REST em JSON:

| Parte | Tecnologias | Pasta |
|---|---|---|
| **Back-end** | Java 25, Spring Boot 4.1, Spring Web MVC, Spring Data JPA (Hibernate), Bean Validation, PostgreSQL, Lombok, Apache POI | [`erp/`](erp) |
| **Front-end** | HTML, CSS e JavaScript puro (ES Modules), Chart.js | [`frontend/`](frontend) |

---

## Funcionalidades

- **Produtos**: CRUD com busca por nome (ignora acentos e maiúsculas/minúsculas), paginação e ordenação.
- **Pessoas**: CRUD de pessoas físicas e jurídicas. A mesma tabela atende clientes e vendedores.
- **Filiais**: cada filial pertence a uma pessoa jurídica e possui endereço completo.
- **Transações**: compras e vendas com múltiplos itens. O estoque é atualizado automaticamente ao criar, editar ou excluir uma transação, e a operação é bloqueada se o estoque ficar negativo.
- **Indicadores**
  - Fluxo de caixa por semana, mês ou ano (entradas, saídas e saldo acumulado), com gráfico.
  - Vendas por região (estado ou cidade) em um intervalo de datas.
- **Exportação**: planilha `.xlsx` com abas Resumo, Estoque, Pessoas, Filiais, Transações, Itens e Fluxo de Caixa.
- **Dados de demonstração**: um *seeder* popula o banco na primeira execução.

---

## Arquitetura

```text
┌────────────────────┐   HTTP / JSON    ┌─────────────────────────────────────┐   JPA    ┌────────────┐
│  Front-end         │ ───────────────► │  Back-end (Spring Boot)             │ ───────► │ PostgreSQL │
│  HTML + CSS + JS   │ ◄─────────────── │  Controller → Service → Repository  │ ◄─────── │  (db: erp) │
└────────────────────┘                  └─────────────────────────────────────┘          └────────────┘
```

### Back-end em camadas

```text
erp/src/main/java/com/softneo/erp/
├── controller/   # Rotas HTTP; recebem e devolvem DTOs, sem regra de negócio
├── service/      # Regras de negócio e transações (@Transactional)
├── repository/   # Acesso a dados (Spring Data JPA, consultas JPQL, projections)
├── model/        # Entidades JPA (Produto, Pessoa, Filial, Transacao, ItemTransacao, Endereco)
├── dto/
│   ├── requests/   # Dados de entrada, com validação (records + Bean Validation)
│   └── responses/  # Dados de saída (a entidade nunca é exposta diretamente)
├── enums/        # NaturezaPessoa, PeriodoFluxoCaixaGrafico, AgrupamentoRegiao
├── exception/    # Exceções de negócio e GlobalExceptionHandler
├── util/         # PaginationUtils (ordenação estável)
└── data/         # DatabaseSeeder (dados de demonstração)
```

Decisões de projeto:

- **DTOs como `record`**: a API não expõe as entidades e valida a entrada antes de chegar ao serviço.
- **Regras de negócio no serviço**, não no controller nem no banco.
- **Tratamento global de erros** (`@RestControllerAdvice`): cada tipo de erro vira um status HTTP coerente e um corpo JSON padronizado.
- **Consultas pensadas para desempenho**: `JOIN FETCH` e `@EntityGraph` evitam o problema de N+1; agregações (fluxo de caixa e vendas por região) são feitas no banco com projections.
- **Paginação segura**: lista de campos permitidos para ordenação e desempate por `id` para que as páginas não se repitam nem se percam.

### Front-end modular

```text
frontend/
├── index.html
├── styles.css
└── js/
    ├── app.js          # Ponto de entrada: inicializa módulos e navegação
    ├── api/            # api-client.js: único ponto de acesso à API
    ├── shared/         # estado, DOM, formatação, paginação, navegação, Chart.js
    └── features/       # produtos, pessoas, filiais, transações, indicadores, exportação
```

Sem framework e sem *bundler*: ES Modules nativos, um módulo por funcionalidade e um objeto de estado compartilhado. O front-end **não calcula estoque**; ele envia a transação e recarrega os dados, pois a regra pertence ao back-end.

---

## Modelo de dados

```text
Pessoa ──< Filial                     (Filial pertence a uma Pessoa JURIDICA)
Pessoa ──< Transacao (cliente)
Pessoa ──< Transacao (vendedor)
Filial ──< Transacao                  (obrigatória em vendas)
Transacao ──< ItemTransacao >── Produto
```

| Tabela | Campos principais |
|---|---|
| `pessoa` | `id`, `nome`, `contato`, `natureza` (`FISICA` / `JURIDICA`) |
| `filial` | `id`, `pessoa_juridica_id`, `nome`, endereço (logradouro, número, complemento, bairro, cidade, estado, CEP). Único por (`pessoa_juridica_id`, `nome`) |
| `produto` | `id`, `nome`, `nome_normalizado`, `descricao`, `preco`, `quantidade` |
| `transacao` | `id`, `cliente_id`, `vendedor_id`, `tipo` (`true` = venda, `false` = compra), `data_transacao`, `filial_id`, `cidade_filial`, `estado_filial` |
| `item_transacao` | `id`, `transacao_id`, `produto_id`, `quantidade`, `preco_unitario`. Único por (`transacao_id`, `produto_id`) |

Pontos de modelagem:

- **Pessoa única** com discriminador `natureza`, em vez de tabelas separadas para cliente, vendedor e empresa.
- **Preço no item**: `item_transacao.preco_unitario` guarda o preço no momento da transação, então mudar o preço do produto não altera o histórico.
- **`nome_normalizado`** (sem acento, em maiúsculas) é preenchido automaticamente e permite busca por nome sem depender de extensões do banco.
- **Cidade e estado da filial copiados na transação** (desnormalização proposital): o relatório de vendas por região fica rápido e preserva o local de origem da venda. Há índice em (`estado_filial`, `cidade_filial`).
- **Outros índices**: (`tipo`, `data_transacao`) para o fluxo de caixa e `filial_id`.
- **Endereço** é um tipo embutido (`@Embeddable`) na filial.

---

## Regras de negócio

- Venda **reduz** o estoque; compra **aumenta**. Estoque final negativo é rejeitado (HTTP 409).
- Editar uma transação recalcula apenas a **diferença** entre o estado antigo e o novo; excluir uma transação desfaz o efeito no estoque. Tudo ocorre em uma única transação de banco (ou tudo é gravado, ou nada).
- Um mesmo produto não pode aparecer duas vezes na mesma transação.
- Toda **venda** exige uma filial; compras podem não ter.
- Só pessoa jurídica pode ter filiais.
- Não é possível excluir pessoa com filiais ou transações, nem filial com transações.
- Preço mínimo de R$ 0,01 e quantidade maior que zero.

---

## API REST

Base: `http://localhost:8080/api/v1`

| Recurso | Endpoints |
|---|---|
| `/produtos` | `GET` (paginado, filtro `nome`), `GET /opcoes`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| `/pessoas` | `GET` (paginado), `GET /opcoes`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| `/filiais` | `GET` (paginado, filtro `pessoaJuridicaId`), `GET /opcoes`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| `/transacoes` | `GET` (paginado), `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| `/indicadores/fluxo-caixa` | `GET ?periodo=SEMANA\|MES\|ANO&dataReferencia=<ISO 8601>` |
| `/indicadores/vendas-por-regiao` | `GET ?inicio=AAAA-MM-DD&fim=AAAA-MM-DD&agrupamento=ESTADO\|CIDADE` |
| `/exportacoes/excel` | `GET`: baixa `softneo-exportacao.xlsx` |

Exemplo de criação de venda:

```http
POST /api/v1/transacoes
Content-Type: application/json

{
  "tipo": true,
  "clienteId": 1,
  "vendedorId": 2,
  "filialId": 1,
  "itens": [
    { "produtoId": 10, "quantidade": 2, "precoUnitario": 15.90 }
  ]
}
```

Códigos de resposta: `201` criado, `204` removido, `400` dados inválidos, `404` não encontrado, `409` violação de regra de negócio (ex.: estoque insuficiente).

---

## Como executar

### Pré-requisitos

- JDK 25
- PostgreSQL com um banco chamado `erp`
- Editor com Live Server (ou outro servidor HTTP estático) para o front-end

### 1. Banco de dados

```sql
CREATE DATABASE erp;
```

As credenciais padrão estão em [`erp/src/main/resources/application.properties`](erp/src/main/resources/application.properties) (`localhost:5432`, usuário `postgres`, senha `postgres`). Ajuste-as para o seu ambiente. As tabelas são criadas automaticamente pelo Hibernate (`ddl-auto=update`).

### 2. Back-end

```bash
cd erp
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

A API sobe em `http://localhost:8080`. Na primeira execução, com o banco vazio, o seeder cadastra produtos, pessoas, filiais e transações de demonstração. Para desativar, use `softneo.seeder.enabled=false`.

### 3. Front-end

Abra a pasta `frontend/` no VS Code e inicie o `index.html` com o **Live Server** (normalmente `http://localhost:5500`).

- Não abra o arquivo por `file://`: os módulos ES exigem um servidor HTTP.
- O back-end só aceita requisições de `http://localhost:5500` e `http://127.0.0.1:5500` (CORS). Se usar outra porta, ajuste as anotações `@CrossOrigin` dos controllers.
- A URL da API fica em `API_BASE_URL`, em `frontend/js/api/api-client.js`.
- O gráfico usa Chart.js carregado por CDN, então é necessário acesso à internet na tela de indicadores.

---

## Possíveis evoluções

- Autenticação e autorização (Spring Security) e perfis de usuário.
- Migrações versionadas com Flyway no lugar de `ddl-auto=update`.
- Testes automatizados de serviço e de API (hoje existe apenas o teste de carga de contexto).
- Configuração de CORS centralizada e credenciais por variáveis de ambiente.
- Perfis `dev` e `prod` e *containerização* com Docker.

---

## Licença

Distribuído sob a licença [Apache 2.0](LICENSE).
