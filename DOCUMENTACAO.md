# Documentação do projeto Quarkus (projeto1)

Atualizado em 13/12/2026

## Visão geral

**PokemonECarros-quarkus** é uma API REST em Quarkus 4.0.2 e Java 21 que expõe o ranking dos 50 carros mais vendidos do Brasil (Fenabrave, acumulado jan–nov/2026) e consulta a PokeAPI pública. Todas as rotas ficam sob o prefixo `/api`.

O projeto foi montado para demonstrar, numa aplicação pequena, os recursos centrais do Quarkus:

- **CRUD com banco** — Hibernate ORM com Panache sobre H2 em memória, carregado com o ranking na inicialização.
- **Login com JWT** — usuários com senha em BCrypt, emissão e validação de token, autorização por papéis (`User`, `Admin`).
- **Cliente HTTP resiliente** — REST Client para a PokeAPI com timeout, fallback e circuit breaker.
- **Observabilidade** — tracing com OpenTelemetry enviado ao Jaeger, métricas Prometheus via Micrometer e health checks.
- **Documentação viva** — OpenAPI com Swagger UI, já com o botão Authorize para colar o token.

## O que foi usado do Quarkus

O projeto usa 15 extensões Quarkus, mais a biblioteca opentelemetry-jdbc e as dependências de teste, com versões gerenciadas pelo BOM `io.quarkus.platform:quarkus-bom:4.0.2`.

| Extensão | Área | Para que é usada no projeto |
| --- | --- | --- |
| `quarkus-rest` | API | Endpoints JAX-RS (`@Path`, `@GET`, `@POST`…) servidos pelo Quarkus REST |
| `quarkus-rest-jsonb` | API | Serializa entidades e records em JSON com JSON-B |
| `quarkus-arc` | Injeção | CDI: `@Inject`, `@ApplicationScoped`, `@RequestScoped`, eventos `@Observes StartupEvent` |
| `quarkus-smallrye-openapi` | Documentação | Gera o OpenAPI e a Swagger UI em `/q/swagger-ui`, com esquema de segurança `jwt` |
| `quarkus-hibernate-orm-panache` | Persistência | Entidades `Carro` e `Usuario` no padrão Active Record (`persist`, `findById`, `list`, `Sort`) |
| `quarkus-jdbc-h2` | Persistência | Banco H2 em memória (`jdbc:h2:mem:default`) |
| `quarkus-rest-client` | Integração | Cliente declarativo `PokemonService` para `https://pokeapi.co/api/v2/` |
| `quarkus-smallrye-fault-tolerance` | Resiliência | `@Timeout`, `@Fallback` e `@CircuitBreaker` nas chamadas à PokeAPI |
| `quarkus-smallrye-health` | Saúde | Checks de liveness e readiness em `/q/health` |
| `quarkus-smallrye-jwt` | Segurança | Valida o token Bearer e aplica `@RolesAllowed` / `@PermitAll` |
| `quarkus-smallrye-jwt-build` | Segurança | Gera e assina o token no login (`Jwt.upn(...).sign()`) |
| `quarkus-elytron-security-common` | Segurança | `BcryptUtil` para gerar e conferir hash BCrypt das senhas |
| `quarkus-opentelemetry` | Telemetria | Traces automáticos de HTTP, REST Client e spans manuais com `Tracer` |
| `opentelemetry-jdbc` | Telemetria | Um span por consulta SQL (`quarkus.datasource.jdbc.telemetry=true`) |
| `quarkus-micrometer` + `quarkus-micrometer-registry-prometheus` | Métricas | Métricas de HTTP, JVM e pool expostas em `/q/metrics` |
| `quarkus-junit` + `rest-assured` | Testes | 36 testes `@QuarkusTest` que chamam a API por HTTP (ver "Testes automatizados") |

O `quarkus-maven-plugin` cuida do build, do modo dev (`quarkus:dev`) e do perfil `native` para compilação nativa com GraalVM. A pasta `src/main/docker` traz quatro Dockerfiles gerados pelo Quarkus: JVM, legacy-jar, native e native-micro.

## Arquitetura

O código fica num único pacote, `com.fe.simari`, organizado por papel: recursos REST que recebem as chamadas, entidades Panache que acessam o banco, um REST Client para a PokeAPI e classes de suporte (health checks e carga inicial de usuários).

![Arquitetura: toda rota protegida passa pelo JWT antes dos recursos](docs/arquitetura.png)

O Prometheus aparece tracejado porque o projeto só expõe `/q/metrics`; o coletor não está configurado.

| Classe | Papel |
| --- | --- |
| `ApplicationDefault` | Define o prefixo `/api` de todas as rotas |
| `AuthResource` | Login: confere senha e emite o JWT |
| `CarroResource` | CRUD e pesquisa do ranking de carros |
| `PokemonResource` | Expõe a PokeAPI e marca o uso de fallback no trace |
| `PokemonService` | REST Client da PokeAPI com timeout, fallback e circuit breaker |
| `SecureResource` | Exemplos de leitura do token e da claim `birthdate` |
| `Carro`, `Usuario` | Entidades Panache |
| `UsuarioSeed` | Cria os usuários de exemplo na inicialização |
| `LivenessCheck`, `ReadinessCheck` | Health checks |
| `GreetingResource`, `FeResources` | Endpoints de estudo (`/hello`, `/fe`) |
| `GenerateToken` (teste) | Gera um token de teste com claim `birthdate` |

## Funcionalidades e endpoints

A API tem três domínios: o ranking de carros (CRUD protegido), a consulta à PokeAPI (pública) e rotas de exemplo de segurança. Todas as rotas abaixo têm o prefixo `/api`, definido em `ApplicationDefault` com `@ApplicationPath("api")`.

### Entidades

| Entidade | Chave | Campos | Origem dos dados |
| --- | --- | --- | --- |
| `Carro` (`PanacheEntity`) | `id` gerado (sequência `carro_seq`) | `posicao`, `marca`, `modelo`, `categoria`, `emplacamentos` | `import.sql` insere os 50 carros do ranking e reinicia a sequência em 51 |
| `Usuario` (`PanacheEntityBase`) | `username` | `senhaHash` (BCrypt), `grupos` (texto separado por vírgula) | `UsuarioSeed` cria os usuários no `StartupEvent` |

O esquema é recriado a cada início (`schema-management.strategy=drop-and-create`), então alterações feitas pela API somem ao reiniciar.

### Endpoints

| Método e caminho | Acesso | O que faz |
| --- | --- | --- |
| `POST /auth/login` | público | Recebe `{"usuario","senha"}` e devolve um JWT válido por 3600 s |
| `GET /carro` | User, Admin | Lista os carros em ordem de posição no ranking |
| `GET /carro/{id}` | User, Admin | Um carro pelo id; 404 se não existir |
| `GET /carro/pesquisa` | User, Admin | Pesquisa com filtros opcionais e combináveis, mais ordenação |
| `GET /carro/findByMarca?marca=` | User, Admin | Carros de uma marca (igualdade, sem diferenciar maiúsculas) |
| `GET /carro/findByCategoria?categoria=` | User, Admin | Carros de uma categoria |
| `POST /carro` | Admin | Cria um carro (o `id` enviado é ignorado) |
| `PUT /carro` | Admin | Altera o carro do `id` informado no corpo |
| `DELETE /carro/{id}` | Admin | Apaga um carro; 404 se não existir |
| `GET /pokemon?limit=20&offset=0` | público | Lista paginada da PokeAPI |
| `GET /pokemon/{nome}` | público | Um pokémon pelo nome ou número |
| `GET /secure/permit-all` | público | Mostra quem está chamando (ou `anonymous`) e os grupos do token |
| `GET /secure/roles-allowed`, `GET /secure/claim` | User, Admin, Tester | Igual ao anterior, mais a claim `birthdate` do token |
| `GET /hello` | público | Texto fixo de exemplo |
| `GET/POST/PUT/DELETE /fe`, `GET /fe/getDiferente` | público | Contador de estudo (lê, incrementa, define, decrementa) e um valor que muda a cada chamada |

### Pesquisa de carros

`GET /carro/pesquisa` aceita estes parâmetros, todos opcionais:

- `id`, `posicao` — valor exato
- `posicaoMin`, `posicaoMax`, `emplacamentosMin`, `emplacamentosMax` — faixas
- `marca`, `modelo` — parte do texto, sem diferenciar maiúsculas
- `categoria` — Hatch, SUV, Sedan, Entrada ou Minivan
- `ordenarPor` — posicao (padrão), marca, modelo, categoria ou emplacamentos; outro valor devolve 400
- `direcao` — asc (padrão) ou desc

A consulta é montada com parâmetros nomeados (`:marca`, `:posicaoMin`…) e o campo de ordenação passa por uma lista permitida, o que evita injeção de SQL/HQL.

### Resiliência na PokeAPI

`PokemonService` é um REST Client com três proteções do SmallRye Fault Tolerance:

- **Timeout** de 3000 ms nas duas chamadas.
- **Fallback**: em erro ou timeout, a resposta vira o texto `Fallback` em vez de uma exceção.
- **Circuit breaker** na listagem: com 2 chamadas e 50% de falha o circuito abre, espera 3000 ms e precisa de 2 sucessos para fechar.

`PokemonResource` marca no trace quando o fallback foi usado (atributo `pokemon.fallback` e evento "PokeAPI indisponível, usando fallback").

## Autenticação e login

O login troca usuário e senha por um JWT assinado com RSA (RS256), válido por 1 hora; as demais rotas protegidas aceitam esse token no cabeçalho `Authorization: Bearer <token>` e liberam o acesso pelos grupos gravados nele.

### Usuários

| Usuário | Senha | Grupos |
| --- | --- | --- |
| `admin` | `admin123` | User, Admin |
| `felipe` | `123456` | User |

`UsuarioSeed` cria esses usuários no `StartupEvent`, guardando só o hash BCrypt gerado por `BcryptUtil.bcryptHash`. A senha em texto nunca vai para o banco.

### Fluxo do login (`AuthResource`)

1. O cliente envia `POST /api/auth/login` com `{"usuario":"admin","senha":"admin123"}`. Corpo ou campo ausente devolve 400.
2. `Usuario.findByUsername` busca o usuário no H2.
3. `BcryptUtil.matches` confere a senha contra o hash, dentro de um span próprio `bcrypt.verificar-senha`.
4. Usuário inexistente ou senha errada devolve 401, sem dizer qual dos dois falhou.
5. Com sucesso, `Jwt.upn(username).groups(grupos).jws().keyId("meuKid").sign()` gera o token. Issuer, validade e chave privada vêm do `application.properties`.
6. A resposta é `{"token":"…","tipo":"Bearer","expiraEm":3600}`.

### Validação do token nas rotas

- O SmallRye JWT confere assinatura com a chave pública `publicKey.json` (JWKS) e o issuer `https://quarkus.io/using-jwt-rbac`.
- `@RolesAllowed` compara os grupos do token com os papéis exigidos: leitura de carros pede User ou Admin; criar, alterar e apagar pede Admin.
- Sem token ou com token inválido a resposta é 401; com token válido mas sem o papel, 403.
- `SecureResource` mostra como ler o token: injeta `JsonWebToken` e uma claim com `@Claim(standard = Claims.birthdate)`.

| Configuração | Valor | Função |
| --- | --- | --- |
| `smallrye.jwt.sign.key.location` | `privateKey.pem` | Chave privada que assina o token no login |
| `smallrye.jwt.new-token.issuer` | `https://quarkus.io/using-jwt-rbac` | Issuer gravado no token |
| `smallrye.jwt.new-token.lifespan` | `3600` | Validade em segundos |
| `mp.jwt.verify.publickey.location` | `publicKey.json` | Chave pública usada na validação |
| `mp.jwt.verify.issuer` | `https://quarkus.io/using-jwt-rbac` | Issuer aceito |

O token do login não traz a claim `birthdate`, então `/secure/claim` responde `birthdate: null` com ele. Para testar essa claim, `GenerateToken` (em `src/test`) gera um token com `birthdate` e grupos User e Admin.

Na Swagger UI, faça o login, copie só o valor de `token` e cole no botão **Authorize** (sem o prefixo `Bearer`).

A chave privada fica em `src/main/resources` apenas para estudo. Em produção ela deve vir de variável de ambiente ou cofre de segredos.

## Telemetria e observabilidade

A aplicação tem os três sinais de observabilidade: traces com OpenTelemetry enviados ao Jaeger, métricas Prometheus pelo Micrometer e logs com o `traceId` de cada requisição. Somam-se a eles os health checks do SmallRye Health.

### Traces (OpenTelemetry → Jaeger)

O Quarkus cria spans sozinho para cada requisição HTTP recebida, cada chamada do REST Client à PokeAPI e, com `opentelemetry-jdbc`, cada consulta SQL. Todo trace é amostrado (`sampler=always_on`) e exportado por OTLP/gRPC para `http://[::1]:4317`, sob o serviço `PokemonECarros-quarkus`.

O código acrescenta informação de negócio aos spans:

| Onde | Atributos e eventos |
| --- | --- |
| `AuthResource.login` | `auth.usuario`, `auth.resultado` (ok / negado), evento "Login recusado" |
| Span manual `bcrypt.verificar-senha` | `auth.senha_confere`; em exceção, `recordException` e status ERROR |
| `CarroResource` | `carro.id`, `carro.quantidade`, `carro.filtro.<campo>`, `carro.ordenacao` |
| `PokemonResource` | `pokemon.limit`, `pokemon.offset`, `pokemon.nome`, `pokemon.fallback`, evento "PokeAPI indisponível, usando fallback" |
| Todos os spans autenticados | `enduser.id` e grupos do token (`quarkus.otel.traces.eusp.enabled=true`) |

O span `bcrypt.verificar-senha` é criado com o `Tracer` injetado (`tracer.spanBuilder(...).startSpan()` + `makeCurrent()`), para mostrar no Jaeger quanto do tempo do login vai na verificação do hash. Os demais atributos usam `Span.current()`, o span HTTP já aberto pelo Quarkus.

### Logs

O formato do console inclui o contexto do trace:

```
quarkus.log.console.format=%d{HH:mm:ss} %-5p traceId=%X{traceId}, spanId=%X{spanId} [%c{2.}] (%t) %s%e%n
```

Com isso, o `traceId` de uma linha de log leva direto ao trace correspondente no Jaeger.

### Métricas (Micrometer + Prometheus)

`quarkus-micrometer-registry-prometheus` publica em `/q/metrics` as métricas padrão do Quarkus: requisições HTTP (contagem e tempo por rota e status), JVM (memória, GC, threads) e pool de conexões. O projeto ainda não registra métricas próprias.

### Health checks (SmallRye Health)

| Check | Endpoint | Regra |
| --- | --- | --- |
| `LivenessCheck` | `/q/health/live` | Sempre UP enquanto a aplicação responde |
| `ReadinessCheck` | `/q/health/ready` | Chama a PokeAPI (`limit=1`); DOWN se a resposta for o fallback |
| Datasource (automático) | `/q/health/ready` | Conexão com o H2 |

`/q/health` mostra todos juntos. Como o readiness depende da PokeAPI, a aplicação fica "não pronta" quando a API externa cai, mesmo com as rotas de carros funcionando.

## Como executar e testar

Com Java 21+ instalado, `./mvnw quarkus:dev` sobe a aplicação em `http://localhost:8080` com recarga automática; o Jaeger é opcional e só é preciso para ver os traces.

### Endereços úteis

| Recurso | URL |
| --- | --- |
| Swagger UI | `http://localhost:8080/q/swagger-ui` |
| Health | `http://localhost:8080/q/health` |
| Métricas Prometheus | `http://localhost:8080/q/metrics` |
| Dev UI | `http://localhost:8080/q/dev-ui` |
| Jaeger | `http://localhost:16686` (serviço PokemonECarros-quarkus) |

### Subir o Jaeger

```
podman run --name=jaeger -d -p 16686:16686 -p 4317:4317 -e COLLECTOR_OTLP_ENABLED=true jaegertracing/all-in-one:latest
```

### Testar o login

O script `testar-token.sh` (Git Bash, com a aplicação rodando) faz o login e testa o token: `./testar-token.sh` entra como admin, `./testar-token.sh felipe 123456` usa outro usuário e `./testar-token.sh eyJ...` testa um token que você já tem. Manualmente, com curl:

```
token=$(curl -s -X POST -H "Content-Type: application/json" -d '{"usuario":"admin","senha":"admin123"}' localhost:8080/api/auth/login | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
curl -s -H "Authorization: Bearer $token" "localhost:8080/api/carro/pesquisa?categoria=SUV&ordenarPor=emplacamentos&direcao=desc"
```

### Testes automatizados

`./mvnw test` roda 36 testes `@QuarkusTest` com REST Assured, sem precisar de internet nem do Jaeger.

| Classe de teste | Testes | O que verifica |
| --- | --- | --- |
| `AuthResourceTest` | 5 | Login devolve token com usuário, grupos e issuer; 401 com senha errada ou usuário inexistente; 400 com campo faltando |
| `CarroResourceTest` | 16 | 401 sem token ou com token inválido; 403 para User em escrita; listagem, busca por id, marca e categoria; pesquisa com filtros, faixas e ordenação; 400 em ordenação inválida; ciclo criar, alterar e apagar do Admin; 404 em id inexistente |
| `SecureResourceTest` | 4 | Acesso anônimo e com token; 401 sem token; `birthdate: null` no token do login |
| `PokemonResourceTest` | 3 | Listagem com paginação, busca por nome e fallback em pokémon inexistente |
| `PokeApiForaDoArTest` | 4 | Com a PokeAPI fora do ar: as rotas devolvem `Fallback`, readiness fica DOWN (503) e liveness continua UP |
| `ObservabilidadeTest` | 4 | `/q/health` UP, métricas Prometheus em `/q/metrics` e OpenAPI com o login e o esquema `jwt` |

No perfil de teste, o REST Client aponta para `FakePokeApiResource`, uma PokeAPI falsa que só existe em `src/test`, e o envio de traces fica desligado (`%test.quarkus.otel.sdk.disabled=true`). `PokeApiForaDoArTest` usa um `QuarkusTestProfile` que aponta o cliente para uma porta sem nada, testando o fallback com uma falha de conexão real. A classe `Tokens` faz o login pela API e devolve o token usado nas chamadas protegidas.

### Empacotar

```
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

Para binário nativo, `./mvnw package -Dnative` (exige GraalVM ou build em container). As imagens de container usam os Dockerfiles em `src/main/docker`.

### Pontos em aberto

- O H2 em memória é recriado a cada início; para persistir dados seria preciso trocar por um banco como PostgreSQL.
