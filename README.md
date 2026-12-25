# URL Shortener API

API REST para encurtamento e redirecionamento de URLs, desenvolvida com Java 21 e Spring Boot 3.4.3.

A aplicação recebe uma URL original, gera um identificador curto aleatório de 10 caracteres alfanuméricos, armazena a associação e disponibiliza um endereço público configurável. As URLs possuem prazo de validade configurável.

## Funcionalidades

- Criação de URLs encurtadas.
- Reutilização do mesmo código curto para solicitações da mesma URL original.
- Geração de identificadores aleatórios de 10 caracteres, com restrição de unicidade no banco.
- Redirecionamento HTTP para a URL original.
- Expiração configurável, com padrão de 10 dias.
- Renovação do prazo de validade quando uma URL original já cadastrada e expirada é solicitada novamente para encurtamento.
- Documentação interativa com Swagger/OpenAPI.
- Verificação de saúde com Spring Boot Actuator.
- Testes automatizados com JUnit 5 e Mockito.
- Empacotamento e execução em container Docker.

## Tecnologias

- Java 21
- Spring Boot 3.4.3
- Spring Web
- Spring Data JPA
- H2 Database
- Springdoc OpenAPI 2.7.0
- Spring Boot Actuator
- Hibernate Validator
- Lombok
- JUnit 5 e Mockito
- Maven Wrapper
- Docker

## Arquitetura e organização

O código está organizado por responsabilidade no pacote `com.site.url`:

| Componente | Responsabilidade |
|---|---|
| `controller` | Recebe as requisições HTTP e define as respostas dos endpoints. |
| `services` | Implementa as regras de negócio de criação, reutilização, expiração e redirecionamento. |
| `repository` | Realiza as operações de persistência por meio do Spring Data JPA. |
| `model` | Contém a entidade JPA que representa a associação entre URL original, código curto e data de expiração. |
| `dto` | Define os formatos de entrada e saída da API. |
| `mapper` | Converte objetos entre DTOs, entidade e representação de resposta. |
| `exception` | Centraliza o tratamento de exceções HTTP. |

## Pré-requisitos

- Java Development Kit (JDK) 21.
- Bash para executar o Maven Wrapper em Linux/macOS.
- Docker, caso deseje construir e executar a imagem de container.

O repositório inclui o Maven Wrapper. Não é necessário instalar uma versão global do Maven.

## Clonagem

```bash
git clone https://github.com/bispobr/Spring-encurtador-url.git
cd Spring-encurtador-url
```

## Execução em desenvolvimento

O perfil `dev` é o perfil padrão. Ele configura a origem pública como `http://localhost:8080` quando `APP_PUBLIC_BASE_URL` não é informada e habilita o console H2.

No Linux/macOS, execute a aplicação com:

```bash
bash ./mvnw spring-boot:run
```

No Windows, utilize:

```bat
mvnw.cmd spring-boot:run
```

A aplicação ficará disponível em `http://localhost:8080`.

O console H2, habilitado somente no perfil `dev`, fica em:

```text
http://localhost:8080/h2-console
```

## Configuração

A aplicação utiliza variáveis de ambiente para configurar a origem pública e o prazo de expiração.

| Variável | Obrigatória | Padrão / comportamento |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Não | O perfil padrão é `dev`. Para execução de produção, informe `prod`. |
| `APP_PUBLIC_BASE_URL` | Sim no perfil `prod` | No perfil `dev`, o padrão é `http://localhost:8080`. Deve ser uma URL absoluta com esquema HTTP ou HTTPS, sem query string ou fragmento. |
| `APP_URL_EXPIRATION_DAYS` | Não | `10` dias. O valor deve ser maior que zero. |

A origem pública configurada é utilizada para montar os links retornados pela API. A aplicação não deriva essa origem automaticamente do cabeçalho `Host` nem de cabeçalhos de proxy. Em ambientes atrás de proxy reverso ou balanceador, configure `APP_PUBLIC_BASE_URL` com a origem externa canônica acessível pelos clientes.

### Exemplo de configuração do perfil de produção

Linux/macOS:

```bash
export SPRING_PROFILES_ACTIVE=prod
export APP_PUBLIC_BASE_URL=https://seu-dominio.example
export APP_URL_EXPIRATION_DAYS=10
bash ./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:APP_PUBLIC_BASE_URL = "https://seu-dominio.example"
$env:APP_URL_EXPIRATION_DAYS = "10"
./mvnw.cmd spring-boot:run
```

## API

### Criar uma URL encurtada

```http
POST /shorten-url
Content-Type: application/json
```

Corpo da requisição:

```json
{
  "urlLonga": "https://www.exemplo.com/"
}
```

O campo `urlLonga` é obrigatório, deve conter uma URL válida e pode ter no máximo 2.048 caracteres.

Resposta de sucesso — HTTP `200 OK`:

```json
{
  "urlCurta": "https://seu-dominio.example/abc1234567"
}
```

O valor de `urlCurta` é o endereço público completo, formado a partir de `APP_PUBLIC_BASE_URL` e do identificador gerado. Solicitações repetidas para a mesma URL original reutilizam o identificador existente. Se o registro estiver expirado, o prazo é renovado antes da resposta.

Respostas documentadas pelo endpoint:

| Código HTTP | Significado |
|---|---|
| `200 OK` | URL encurtada criada ou identificador existente reutilizado. |
| `400 Bad Request` | Corpo JSON inválido ou dados de entrada que não atendem à validação. |
| `500 Internal Server Error` | Erro interno não tratado como erro de validação. |

### Redirecionar para a URL original

```http
GET /{urlcurta}
```

Exemplo:

```http
GET /abc1234567
```

Quando o identificador existe e ainda está válido, a API responde com HTTP `302 Found` e informa a URL original no cabeçalho `Location`.

| Código HTTP | Significado |
|---|---|
| `302 Found` | Identificador encontrado e válido; o cabeçalho `Location` contém o destino. |
| `404 Not Found` | Identificador inexistente ou expirado. |

Quando uma URL expirada é consultada pelo endpoint de redirecionamento, seu registro é removido e a resposta é `404 Not Found`.

## Swagger / OpenAPI

Com a aplicação em execução, a interface interativa da documentação fica disponível em:

```text
http://localhost:8080/swagger-ui/index.html
```

## Actuator

A configuração da aplicação expõe somente o endpoint de saúde:

```text
http://localhost:8080/actuator/health
```

Os detalhes internos de saúde não são exibidos pela configuração padrão. Outros endpoints do Actuator não estão incluídos na exposição HTTP configurada.

## Testes

Execute a suíte automatizada com o Maven Wrapper.

Linux/macOS:

```bash
bash ./mvnw test
```

Windows:

```bat
mvnw.cmd test
```

**Evidência da Etapa 06:** a execução registrada no processo de validação do projeto reportou 19 testes, sem falhas, erros ou testes ignorados. Esse resultado corresponde à execução documentada naquela etapa; não representa uma nova execução realizada durante a atualização deste README.

## Docker

O Dockerfile utiliza uma imagem de runtime Eclipse Temurin Java 21 JRE e executa a aplicação com usuário não privilegiado. O arquivo JAR precisa ser gerado antes da construção da imagem.

### Construir o pacote

Linux/macOS:

```bash
bash ./mvnw clean package
```

Windows:

```bat
mvnw.cmd clean package
```

### Construir a imagem

```bash
docker build -t url .
```

### Executar o container

Informe explicitamente o perfil e a origem pública. Para teste local do container:

```bash
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e APP_PUBLIC_BASE_URL=http://localhost:8080 \
  -e APP_URL_EXPIRATION_DAYS=10 \
  url
```

Em uma implantação real, substitua `APP_PUBLIC_BASE_URL` pela origem HTTPS pública utilizada pelos clientes e forneça as variáveis de ambiente conforme a configuração do ambiente de execução.

## Persistência e limitações conhecidas

A configuração atual utiliza H2 em memória (`jdbc:h2:mem:testdb`) também no perfil `prod`. Portanto, os dados não possuem persistência durável e são perdidos quando o processo da aplicação é encerrado ou reiniciado. O uso de H2 em memória no perfil de produção deve ser considerado uma limitação da configuração atual, não uma garantia de armazenamento permanente.

Para uma implantação que exija retenção dos dados entre reinicializações ou múltiplas instâncias, será necessário planejar a adoção e a configuração de um banco de dados persistente. Essa evolução não faz parte do escopo desta documentação.

## Estado do projeto

API REST baseada em Spring Boot para criação e redirecionamento de URLs encurtadas, com validação de entrada, expiração configurável, documentação OpenAPI, endpoint de saúde e testes automatizados.
