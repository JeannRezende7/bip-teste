🏦 BIP — Resumo do Projeto

Sistema fullstack com frontend + API Spring Boot + banco H2, focado em gerenciar e transferir benefícios com segurança.

📐 Arquitetura
Frontend (HTML/JS) → consome API
Controller → endpoints REST
Service → regras e validações
Repository (JPA) → acesso ao banco
Banco H2 → dados em memória
🚀 Execução
Backend: mvn spring-boot:run (porta 8080)
Frontend: abrir index.html
Testes: mvn test

📋 API

Principais endpoints:

CRUD: /api/v1/beneficios
Transferência: /api/v1/beneficios/transfer

Retornos:

204 OK
400 inválido
404 não encontrado
409 concorrência
422 saldo insuficiente

🧪 Testes
Unitários (Service)
Integração (Controller)
Cobrem cenários de erro e sucesso

⚙️ Decisões técnicas
H2 (simples pra rodar)
Lock pessimista + otimista
@Transactional com rollback
Tratamento global de exceções
CORS liberado pro frontend