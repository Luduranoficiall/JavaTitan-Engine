# JavaTitan-Engine

Eu sou Lucas Duran, fundador e engenheiro-chefe da Luduranoficiall. Eu desenvolvi o JavaTitan-Engine em Java puro, sem framework web, como motor de processamento de dados e regras financeiras com validações, API, relatórios de conferência e testes.

Falar comigo no WhatsApp: https://wa.me/5512996262600

## Preço

Implantação a partir de R$ 7.997. Mensalidade de Operação do JavaTitan-Engine a partir de R$ 497/mês, quando contratada.

Implementation from US$ 1,600. JavaTitan-Engine operation monthly fee from US$ 100/month, when contracted.

Implementación desde € 1.335. Mensualidad de operación del JavaTitan-Engine desde € 85/mes, cuando se contrata.

O escopo inicial cobre um cliente e um ambiente, até duas fontes documentadas e acessíveis, um fluxo principal em lote, um conjunto fechado de regras financeiras, validações, registro de rejeições, até três relatórios, testes de aceitação com amostra do cliente e documentação. Infraestrutura, banco, licenças e terceiros ficam na conta do cliente.

Streaming em tempo real, ERP sem documentação, contabilidade ou fiscal, pagamentos, migração histórica ampla, Data Warehouse, BI corporativo, interface complexa e alta disponibilidade ficam fora do escopo inicial. Volume e desempenho só são afirmados depois de teste com os dados e o ambiente do cliente.

## O que eu entrego neste repositório

- API em Java puro com `GET /health`, `POST /api/calcular`, `POST /api/calcular-secure` e `GET /metrics` somente local.
- Regras por plano com `BigDecimal`. Na resposta, `taxaAplicada` é o valor monetário calculado, não a alíquota.
- JWT HS256 com expiração, plano e emissor e audiência opcionais.
- Payload AES-GCM com chave compartilhada por variável de ambiente no endpoint seguro. TLS e mTLS são opcionais por keystore. Eu não chamo isso de criptografia ponta a ponta, porque não há troca de chaves entre as pontas.
- Limite de corpo, rate limit, validação de valor, campos duplicados rejeitados e identificador de requisição saneado.
- Persistência em memória ou JDBC opcional, conforme o ambiente.
- Runners de conferência, gerador de relatório e smoke test.
- Demonstração pública separada, com dados fictícios, limite próprio e nenhuma persistência.

O parsing de JSON é manual e propositalmente pequeno. Ele atende ao contrato fechado desta API e não substitui um parser JSON completo para documentos arbitrários.

## Segurança

Não existe credencial padrão. Sem `JAVATITAN_JWT_SECRET`, a API e os runners param com erro claro. Sem `JAVATITAN_KEYSTORE_PASSWORD` com pelo menos 12 caracteres, eu não gero keystore. Segredos vivem só no ambiente da plataforma ou em arquivo local ignorado pelo Git.

Credenciais padrão que existiram no histórico antigo deste repositório não devem ser reutilizadas em nenhum ambiente. O histórico não foi reescrito nesta correção.

## Demonstração segura

`DemoServer` é o único ponto de entrada pensado para a vitrine pública. Ele não usa JWT, banco, TLS próprio nem dados reais, aceita valor fictício de até 1.000.000, limita requisições e não guarda o cálculo. Em produção pública, ele deve ficar atrás do HTTPS da plataforma.

```bash
javac -encoding UTF-8 -d out $(find src/main -name "*.java")
PORT=8080 java -cp out com.javatitan.engine.DemoServer
```

## API de produção

Eu configuro os segredos no ambiente, nunca no código. Os nomes estão em `env.example`, com todos os campos sensíveis vazios.

```bash
javac -encoding UTF-8 -d out $(find src/main -name "*.java")
java -cp out com.javatitan.engine.MotorFinanceiro
```

Antes do comando, eu defino JAVATITAN_JWT_SECRET no ambiente com um segredo aleatório longo guardado pela plataforma.

## Testes

```bash
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out com.javatitan.engine.JavaTitanTests
JAVA_BIN=java CLASSPATH=out python3 tests/http_smoke.py
```

Os testes usam dados 100% fictícios e segredos efêmeros gerados na hora. A amostra em `demo/propostas-ficticias.csv` também é fictícia.

## Deploy da demonstração

Eu deixei `Dockerfile` e `render.yaml` prontos para publicar somente a demonstração no Render, no plano gratuito, com health check em `/health`. A API de produção não sobe nesse serviço público.

## Contato

A Luduranoficiall é uma empresa de São José dos Campos, 100% home office, atendendo todo o Brasil. CNPJ MEI 65.222.435/0001-26. Meu atendimento é 100% por texto no WhatsApp https://wa.me/5512996262600 e eu emito Nota Fiscal.
