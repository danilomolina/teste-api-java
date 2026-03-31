# Mater Imperium API

API para processamento de arquivos com validação de cabeçalho, processamento assíncrono em background, e consulta de resultados com controle de acesso por roles.

## Stack Tecnológica

- **Java 21** + **Spring Boot 3.3.x**
- **Spring Security** → Autenticação Bearer + controle de roles
- **@Async + ThreadPoolExecutor** → Processamento em background
- **Spring Data JPA** → Persistência
- **H2** → Banco relacional em memória (dev)
- **PostgreSQL** → Suporte para produção
- **Flyway** → Migrations do banco

## Estrutura do Projeto

```
src/main/java/com/materimperium/
├── config/
│   ├── SecurityConfig.java          # Bearer token + roles
│   └── AsyncConfig.java             # ThreadPool para background
├── controller/
│   ├── UploadController.java        # POST /upload (role: ENVIO)
│   ├── ProgressController.java      # GET /progress/{id} (ENVIO + CONSULTA)
│   └── ResultController.java        # GET /result/{id} (role: CONSULTA)
├── service/
│   ├── FileValidationService.java   # Valida cabeçalho do arquivo
│   ├── FileProcessingService.java   # Processamento assíncrono
│   └── SummaryService.java          # Monta o resumo final
├── model/
│   ├── FileUpload.java              # Entidade: id, status, createdAt
│   └── RecordSummary.java           # Entidade: fileUploadId, registro, total
├── repository/
│   ├── FileUploadRepository.java
│   └── RecordSummaryRepository.java
├── security/
│   └── BearerTokenFilter.java       # Intercepta e valida o token
└── MaterImperiumApplication.java
```

## Pré-requisitos

- **Java 21** ou superior
- **Maven 3.8+**

## Como Executar

### 1. Clonar o repositório
```bash
git clone <url-do-repositório>
cd teste-ai
```

### 2. Compilar e executar

> **Pré-requisito:** Java 21+ instalado. Caso não tenha, o Maven Wrapper pode baixar automaticamente.

No Windows (PowerShell):
```powershell
# Configurar JAVA_HOME (ajuste o caminho para seu JDK 21)
$env:JAVA_HOME = "C:\caminho\para\jdk-21"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

.\mvnw.cmd spring-boot:run
```

No Linux/Mac:
```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em: `http://localhost:8080`

### 3. Console H2 (opcional)
Acesse `http://localhost:8080/h2-console` com:
- **JDBC URL:** `jdbc:h2:mem:materimperium`
- **User:** `sa`
- **Password:** *(vazio)*

## Autenticação

A API utiliza **Bearer Token** para autenticação. Os tokens estão configurados em memória:

| Token | Roles |
|-------|-------|
| `token-envio-123` | ENVIO |
| `token-consulta-456` | CONSULTA |
| `token-admin-789` | ENVIO, CONSULTA |

### Header de autenticação:
```
Authorization: Bearer <token>
```

## Endpoints

### POST /upload
**Role necessária:** `ENVIO`

Envia um arquivo para processamento. O cabeçalho é validado antes do processamento.

**Validações do cabeçalho:**
- Linha 1 deve começar com `|0000|017|` ou `|0000|006|`
- Linha 2 deve conter exatamente `|0001|0|`

```bash
curl -X POST http://localhost:8080/upload \
  -H "Authorization: Bearer token-envio-123" \
  -F "file=@arquivo.txt"
```

**Resposta (202 Accepted):**
```json
{
  "id": "uuid-gerado",
  "status": "EM_PROCESSAMENTO",
  "message": "Arquivo recebido com sucesso. Use o ID para acompanhar o progresso."
}
```

**Resposta de erro de validação (400):**
```json
{
  "error": "VALIDACAO_FALHOU",
  "message": "Cabeçalho inválido. A primeira linha deve começar com '|0000|017|' ou '|0000|006|'."
}
```

---

### GET /progress/{id}
**Roles necessárias:** `ENVIO` ou `CONSULTA`

Consulta o progresso do processamento.

```bash
curl http://localhost:8080/progress/{id} \
  -H "Authorization: Bearer token-envio-123"
```

**Resposta (200):**
```json
{
  "id": "uuid",
  "status": "EM_PROCESSAMENTO",
  "originalFilename": "arquivo.txt",
  "totalLines": 10000,
  "processedLines": 5000,
  "createdAt": "2026-03-30T10:00:00",
  "updatedAt": "2026-03-30T10:00:05"
}
```

---

### GET /result/{id}
**Role necessária:** `CONSULTA`

Consulta o resultado do processamento com resumo.

```bash
curl http://localhost:8080/result/{id} \
  -H "Authorization: Bearer token-consulta-456"
```

**Resposta (200) - Processamento concluído:**
```json
{
  "id": "uuid",
  "status": "FINALIZADO_COM_SUCESSO",
  "originalFilename": "arquivo.txt",
  "totalLines": 100,
  "processedLines": 100,
  "createdAt": "2026-03-30T10:00:00",
  "updatedAt": "2026-03-30T10:00:02",
  "resumo": [
    { "registro": "0000", "total": 1 },
    { "registro": "0001", "total": 1 },
    { "registro": "0100", "total": 5 },
    { "registro": "0200", "total": 10 }
  ]
}
```

**Resposta (409) - Ainda em processamento:**
```json
{
  "error": "EM_PROCESSAMENTO",
  "message": "O arquivo ainda está sendo processado. Tente novamente mais tarde."
}
```

## Estados de Processamento

| Status | Descrição |
|--------|-----------|
| `EM_PROCESSAMENTO` | Arquivo sendo processado em background |
| `FINALIZADO_COM_SUCESSO` | Processamento concluído sem erros |
| `FINALIZADO_COM_ERROS` | Processamento concluído com erros |

## Otimização para Arquivos Grandes (até 1GB)

- **Streaming line-by-line:** O arquivo é lido linha a linha com `BufferedReader`, sem carregar tudo em memória
- **Arquivo temporário:** O multipart é salvo em disco e removido após processamento
- **Processamento assíncrono:** O upload retorna imediatamente; o processamento ocorre em background
- **Atualização em batch:** O progresso é atualizado a cada 5.000 linhas processadas
- **ThreadPool configurável:** Pool de threads dedicado para processamento de arquivos

### Testes com cURL

> No Windows, use `curl.exe` (não `curl`) para evitar conflito com o alias do PowerShell.

### Fluxo completo:

```bash
# 1. Upload (perfil ENVIO)
curl.exe -X POST http://localhost:8080/upload \
  -H "Authorization: Bearer token-envio-123" \
  -F "file=@seu_arquivo.txt"

# 2. Consultar progresso (perfil ENVIO ou CONSULTA)
curl.exe http://localhost:8080/progress/{ID_RETORNADO} \
  -H "Authorization: Bearer token-envio-123"

# 3. Consultar resultado (perfil CONSULTA)
curl.exe http://localhost:8080/result/{ID_RETORNADO} \
  -H "Authorization: Bearer token-consulta-456"
```

### Testes de permissão:

```bash
# Tentativa de upload sem token (deve retornar 403)
curl.exe -X POST http://localhost:8080/upload -F "file=@arquivo.txt"

# Tentativa de upload com perfil CONSULTA (deve retornar 403)
curl.exe -X POST http://localhost:8080/upload \
  -H "Authorization: Bearer token-consulta-456" \
  -F "file=@arquivo.txt"

# Tentativa de result com perfil ENVIO (deve retornar 403)
curl.exe http://localhost:8080/result/{id} \
  -H "Authorization: Bearer token-envio-123"

# Admin pode acessar tudo
curl.exe http://localhost:8080/progress/{id} \
  -H "Authorization: Bearer token-admin-789"
```

## Configuração para PostgreSQL (Produção)

Altere o `application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/materimperium
spring.datasource.driver-class-name=org.postgresql.Driver
spring.datasource.username=seu_usuario
spring.datasource.password=sua_senha
```

E ajuste a migration `V1__create_tables.sql` substituindo `AUTO_INCREMENT` por `GENERATED ALWAYS AS IDENTITY`.
