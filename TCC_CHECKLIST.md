# Checklist de conferência do JavaTitan-Engine

Conferência de 10/12/2026, com dados fictícios e segredos efêmeros.

- [x] Objetivo, escopo inicial, limites e preço documentados no README.
- [x] Cinco credenciais padrão removidas do código atual.
- [x] Falha clara sem segredo JWT e sem senha de keystore.
- [x] Exemplos de ambiente com campos sensíveis vazios.
- [x] Compilação em Java 21.
- [x] 15 testes de núcleo: regras, limites, JSON, JWT, AES-GCM e rate limit.
- [x] 8 testes HTTP externos: health, cálculo autenticado, request id, 401, métricas locais e demonstração.
- [x] Demonstração fictícia sem persistência, com preço e WhatsApp.
- [x] Dockerfile e render.yaml somente da demonstração.
- [ ] TLS e mTLS de um cliente real, que dependem de certificados e ambiente do cliente.
- [ ] Benchmark de volume e desempenho, que depende de amostra, hardware e critérios de aceitação.
- [ ] Deploy público e conferência da URL.

O smoke Java completo continua em JavaTitanTests para ambiente com TCP local livre. Na máquina desta conferência, o cliente TCP do Java foi bloqueado pelo ambiente, então eu conferi os mesmos caminhos HTTP com cliente externo em tests/http_smoke.py, sem fingir que o cliente Java rodou aqui.
