# ADR-003: Clienți REST (`RestClient` / `@HttpExchange`) și profilul `stub`

- **Status:** Propus
- **Data:** 27.10.2026; actualizat 07.12.2026 prin [ADR-005](ADR-005-arhitectura-simplificata.md): singurul client între servicii este `WalletClient`
- **Proprietar:** M (finalizează în S3, odată cu `WalletClient` din auction-service)
- **Aprobat de:** M

## Context

**Cine pe cine apelează:** auction-service apelează portofelul din user-service. Modulul `bid` rezervă și eliberează fonduri, iar modulul `auction` cere decontarea la închidere.

K și M trebuie să-și poată dezvolta și testa modulele **înainte** ca portofelul din user-service (D) să fie gata. Cursul cere comunicare REST între microservicii.

## Opțiuni analizate

1. **`RestClient` din Spring Framework 7**, eventual în spatele unor interfețe `@HttpExchange` (HTTP service clients).
   - (+) Inclus în `spring-boot-starter-webmvc`, fără dependențe noi.
   - (+) API sincron, ușor de înțeles.
   - (+) Timeouts configurabile prin `ClientHttpRequestFactory`.
2. **OpenFeign** (Spring Cloud).
   - (+) Interfețe declarative.
   - (−) Încă o dependență Spring Cloud de aliniat cu Boot 4; `@HttpExchange` oferă deja același stil.
3. **`WebClient`** (reactiv).
   - (−) Aduce modelul reactiv în servicii care sunt MVC/blocante. Inutil aici.

## Decizie (propusă)

**Opțiunea 1:**

- **Interfață Java:** dependența externă este interfața `WalletClient`, din pachetul `client` al auction-service.
- **Două implementări:**
  - HTTP, cu `RestClient` sau `@HttpExchange`, activă implicit;
  - `@Profile("stub")`, în memorie, cu date fixe sau configurabile, folosită când dependența nu e gata.
- **Configurare:** URL-ul de bază vine din `USER_SERVICE_URL`, cu valoarea implicită `http://localhost:8081`. Timeouts: connect 2 s, read 5 s.
- **Header:** toate apelurile `/internal/**` trimit `X-Internal-Key`.

## Consecințe

- **Rulare cu stub:** `./mvnw spring-boot:run -Dspring-boot.run.profiles=stub` pornește auction-service fără user-service.
- **Teste unitare:** folosesc mock-uri ale interfețelor (`@MockitoBean` sau Mockito simplu).
- **Erori:** un 409 de la serviciul apelat se traduce în aceeași eroare de domeniu (de ex. `INSUFFICIENT_FUNDS`). Un timeout sau un 5xx devine 503 `SERVICE_UNAVAILABLE`.
- **Fără circuit breaker în v1.** Resilience4j rămâne o evoluție posibilă.
