# URL Shortener API

API REST desenvolvida com Java e Spring Boot para encurtamento e redirecionamento de URLs.

O serviço recebe uma URL original, gera um identificador curto aleatório, armazena a associação e disponibiliza um link público configurável. As URLs encurtadas possuem prazo de validade configurável.

## Funcionalidades

- Criação idempotente de URLs encurtadas
- Geração de identificadores aleatórios com unicidade garantida pelo banco
- Identificadores de 10 caracteres alfanuméricos
- Armazenamento e redirecionamento das URLs
- Expiração configurável das URLs (padrão: 10 dias)
- Documentação interativa com Swagger/OpenAPI
- Monitoramento de saúde com Spring Boot Actuator
- Testes automatizados com JUnit 5 e Mockito
- Execução em container Docker

## Tecnologias

- Java 21+
- Spring Boot 3.4.3
- Spring Web
- Spring Data JPA
- H2 Database
- Springdoc OpenAPI
- Spring Boot Actuator
- Lombok
- JUnit 5
- Mockito
- Maven
- Docker

## Requisitos

- Java 21+
- Maven
- Docker (opcional)

## Executando em desenvolvimento

Clone o repositório:

```bash
git clone https://github.com/bispobr/Spring-encurtador-url.git
cd Spring-encurtador-url
```

O perfil `dev` é ativado por padrão e utiliza `http://localhost:8080` como origem pública. Execute:

```bash
mvn spring-boot:run
```

O console H2 fica disponível somente nesse perfil, em:

```text
http://localhost:8080/h2-console
```

## Configuração de produção

Ative o perfil `prod` e informe a origem pública canônica. A variável `APP_PUBLIC_BASE_URL` é obrigatória em produção. O prazo de validade pode ser ajustado com `APP_URL_EXPIRATION_DAYS` (padrão: 10 dias).

Exemplo:

```bash
export SPRING_PROFILES_ACTIVE=prod
export APP_PUBLIC_BASE_URL=https://seu-dominio.example
export APP_URL_EXPIRATION_DAYS=10
java -jar target/url-0.0.1-SNAPSHOT.jar
```

A aplicação não utiliza automaticamente o cabeçalho `Host` nem cabeçalhos de proxy para montar os links públicos. Configure a variável com a origem externa efetivamente utilizada pelos clientes.

## Swagger / OpenAPI

Com a aplicação em execução, acesse:

```text
http://localhost:8080/swagger-ui/index.html
```

## Actuator

Somente o endpoint de saúde é exposto pela configuração padrão:

```text
http://localhost:8080/actuator/health
```

Detalhes internos de saúde e métricas não são expostos publicamente.

## API Endpoints

### Criar URL encurtada

```http
POST /shorten-url
Content-Type: application/json
```

Exemplo de requisição:

```json
{
  "urlLonga": "https://www.exemplo.com/"
}
```

O campo `urlLonga` é obrigatório, deve conter uma URL válida e aceita no máximo 2.048 caracteres. Solicitações repetidas para a mesma URL original reutilizam o código curto existente.

### Redirecionar para a URL original

```http
GET /{encurtamento}
```

O parâmetro `encurtamento` corresponde ao identificador gerado no processo de criação da URL.

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `encurtamento` | `String` | Identificador da URL encurtada. |

## Persistência

O projeto utiliza H2 em memória para desenvolvimento e testes. A configuração de um banco de dados persistente para produção deve ser definida conforme o ambiente de implantação.

## Testes

Execute os testes com:

```bash
mvn test
```

## Docker

Gere o pacote da aplicação:

```bash
mvn clean package
```

Gere a imagem Docker:

```bash
docker build -t url .
```

Execute o container em desenvolvimento:

```bash
docker run -p 8080:8080 url
```

Para produção, configure as variáveis de ambiente e o perfil `prod` no container.

## Status

Projeto de API REST com Spring Boot, persistência JPA, geração e redirecionamento de URLs encurtadas, documentação OpenAPI, monitoramento de saúde e testes automatizados.
