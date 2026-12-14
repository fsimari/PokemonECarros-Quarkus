# PokemonECarros-quarkus

[![Testes](https://github.com/fsimari/PokemonECarros-Quarkus/actions/workflows/testes.yml/badge.svg)](https://github.com/fsimari/PokemonECarros-Quarkus/actions/workflows/testes.yml)

API REST em **Quarkus 4** e **Java 21** com o ranking dos **carros mais vendidos do Brasil** (Fenabrave, acumulado jan–nov/2026) e consulta à **PokeAPI**. Login com JWT e BCrypt, autorização por papéis, Panache com H2, resiliência com Fault Tolerance, tracing com OpenTelemetry e Jaeger, métricas com Prometheus, health checks e Swagger UI.

Documentação completa em [DOCUMENTACAO.md](docs/DOCUMENTACAO.md) (também em [Word](docs/DOCUMENTACAO.docx) e [PDF](docs/DOCUMENTACAO.pdf)).

## Tecnologias

| Área | Tecnologia |
|---|---|
| Framework | Quarkus 4, Java 21 |
| API e documentação | Quarkus REST, JSON-B, SmallRye OpenAPI (Swagger UI) |
| Banco de dados | Hibernate ORM com Panache, H2 em memória |
| Segurança | SmallRye JWT (validação e geração), BCrypt, `@RolesAllowed` |
| Cliente HTTP e resiliência | REST Client, SmallRye Fault Tolerance (timeout, fallback, circuit breaker) |
| Saúde | SmallRye Health (liveness e readiness) |
| Tracing | OpenTelemetry, enviando para o Jaeger |
| Métricas | Micrometer com registry Prometheus |
| Testes | JUnit (`@QuarkusTest`) e REST Assured |
| Containers | Podman |

## Endpoints (prefixo `/api`)

| Método e caminho | Acesso | Descrição |
|---|---|---|
| `POST /auth/login` | público | recebe `{"usuario","senha"}` e devolve um token JWT válido por 1 hora |
| `GET /carro` | User, Admin | lista os 50 carros em ordem do ranking |
| `GET /carro/{id}` | User, Admin | um carro pelo id |
| `GET /carro/pesquisa` | User, Admin | pesquisa por todos os campos (filtros opcionais e ordenação) |
| `GET /carro/findByMarca`, `GET /carro/findByCategoria` | User, Admin | buscas simples |
| `POST /carro`, `PUT /carro`, `DELETE /carro/{id}` | Admin | criar, alterar e apagar |
| `GET /pokemon?limit=&offset=` | público | lista de pokémons (PokeAPI) |
| `GET /pokemon/{nome}` | público | um pokémon pelo nome ou número |
| `GET /secure/permit-all`, `/secure/roles-allowed`, `/secure/claim` | variado | exemplos de JWT |

Usuários de exemplo: `admin` / `admin123` (User, Admin) e `felipe` / `123456` (User).

## Como rodar

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.4.101-hotspot"   # se o JAVA_HOME não estiver configurado
./mvnw quarkus:dev
```

- Swagger UI: <http://localhost:8080/q/swagger-ui> (faça login e use o botão **Authorize**)
- Health: <http://localhost:8080/q/health>
- Métricas (Prometheus): <http://localhost:8080/q/metrics>
- Dev UI: <http://localhost:8080/q/dev-ui>

### Jaeger (tracing)

```bash
podman run --name=jaeger -d -p 16686:16686 -p 4317:4317 -e COLLECTOR_OTLP_ENABLED=true jaegertracing/all-in-one:latest
```

Abra <http://localhost:16686> e escolha o serviço **PokemonECarros-quarkus**.

## Testando o token

```bash
./testar-token.sh                  # login como admin
./testar-token.sh felipe 123456    # login com outro usuário
```

Ou manualmente:

```bash
token=$(curl -s -X POST -H "Content-Type: application/json" -d '{"usuario":"admin","senha":"admin123"}' localhost:8080/api/auth/login | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
curl -s -H "Authorization: Bearer $token" "localhost:8080/api/carro/pesquisa?categoria=SUV"
```

## Testes automatizados

```bash
./mvnw test
```

São 36 testes `@QuarkusTest` com REST Assured, que chamam a API por HTTP. Não precisam de internet nem do Jaeger.

| Classe de teste | Testes | O que verifica |
|---|---|---|
| `AuthResourceTest` | 5 | Login devolve token com usuário, grupos e issuer; 401 com senha errada ou usuário inexistente; 400 com campo faltando |
| `CarroResourceTest` | 16 | 401 sem token; 403 para User em escrita; listagem, buscas e pesquisa com filtros e ordenação; ciclo criar, alterar e apagar do Admin; 404 em id inexistente |
| `SecureResourceTest` | 4 | Acesso anônimo e com token; 401 sem token; claim `birthdate` |
| `PokemonResourceTest` | 3 | Listagem com paginação, busca por nome e fallback em pokémon inexistente |
| `PokeApiForaDoArTest` | 4 | Com a PokeAPI fora do ar: rotas devolvem `Fallback`, readiness DOWN (503), liveness UP |
| `ObservabilidadeTest` | 4 | `/q/health`, métricas em `/q/metrics` e OpenAPI |

No perfil de teste, o REST Client usa uma PokeAPI falsa (`FakePokeApiResource`, só em `src/test`) e o envio de traces fica desligado. Detalhes em [DOCUMENTACAO.md](docs/DOCUMENTACAO.md#testes-automatizados).

## Empacotar

```bash
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

> A chave privada `src/main/resources/privateKey.pem` existe só para estudo. Não a publique em repositório público: em produção, ela deve vir de uma variável de ambiente ou de um cofre de segredos.
