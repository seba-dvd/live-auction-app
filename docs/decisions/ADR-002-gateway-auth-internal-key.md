# ADR-002: Autentificare la gateway + cheie internă între servicii

- **Status:** Propus (implementat pe `d/user-gateway` în S3; devine „Acceptat” după aprobarea lui M)
- **Data:** 27.10.2026; actualizat 07.12.2026 prin [ADR-005](ADR-005-arhitectura-simplificata.md): identitatea se propagă doar prin `X-User-Name`, iar WebSocket-ul este servit de auction-service
- **Proprietar:** D (finalizează în S3, odată cu filtrul JWT din gateway)
- **Aprobat de:** M

## Context

**Cerințe:**
- Toate cererile din browser trec prin api-gateway.
- Serviciile trebuie să știe **cine** face cererea (username-ul).
- Endpoint-urile `/internal/**` trebuie să fie apelabile doar de celelalte servicii.
- Echipa are 5 membri cu experiență diferită în Spring Security, iar Spring Boot 4 / Security 7 diferă de tutorialele pentru Boot 3.

## Opțiuni analizate

1. **Gateway-ul validează JWT-ul și propagă identitatea printr-un header** (`X-User-Name`). Serviciile au încredere în header. Apelurile interne folosesc o cheie partajată (`X-Internal-Key`).
   - (+) Un singur loc de configurat și de testat pentru securitate.
   - (+) Serviciile rămân simple: citesc un header.
   - (−) Serviciile nu trebuie expuse direct în producție, pentru că oricine le-ar putea trimite header-e false. Asta se rezolvă cu porturi nepublicate și cu ștergerea header-elor la gateway.
2. **Fiecare serviciu validează JWT-ul** (resource server peste tot).
   - (+) Apărare în profunzime.
   - (−) Configurație de securitate duplicată în fiecare serviciu, mai multe locuri pentru greșeli și secretul JWT distribuit peste tot.
3. **mTLS / service mesh între servicii.**
   - (+) Identitate criptografică a serviciilor.
   - (−) Mult prea complex pentru proiect.

## Decizie (propusă)

**Opțiunea 1:**

- **Gateway-ul:**
  - folosește `oauth2ResourceServer` reactiv, cu decodor HS256;
  - **șterge** header-ele `X-User-Name` și `X-Internal-Key` venite de la client, apoi adaugă `X-User-Name` din token (`sub`);
  - nu are rută pentru `/internal/**`.
- **Excepția WebSocket:** auction-service (modulul `live`) validează JWT-ul din cadrul STOMP `CONNECT`, pentru că gateway-ul doar face proxy pe conexiunea WebSocket.
- **Token expirat pe o rută publică:** cererea trece **ca anonimă**, fără header-ele de identitate. Navigarea nu se blochează, iar front-end-ul cere re-autentificare doar pe acțiunile protejate.

## Implementare (S3, D-S3-06)

- **Token invalid pe o rută publică.** Cu `oauth2ResourceServer`, filtrul de bearer token rulează înaintea autorizării, deci un token expirat ar primi 401 chiar și pe rutele `permitAll()`. Dintre cele două variante din ghidul lui D s-a ales un `ServerAuthenticationConverter` propriu (`PublicRouteBearerTokenConverter`):
  - pe o rută publică, un token malformat, expirat sau semnat cu alt secret e ignorat, iar cererea trece ca anonimă;
  - un token **valid** pe o rută publică se păstrează, deci serviciile primesc `X-User-Name` și acolo (§2.2, pasul 3 din contracte);
  - pe rutele protejate, orice token invalid dă 401.

  Varianta respinsă, ștergerea header-ului `Authorization` pe rutele publice, ar fi pierdut identitatea utilizatorilor autentificați pe aceste rute.
- **Validarea tokenului:** semnătura HS256, `exp`/`nbf` (toleranță de 60 s) și `iss = live-auction-user-service`. Secretul trebuie să aibă cel puțin 32 de octeți, altfel gateway-ul și user-service nu pornesc.
- **Header-ele:** `UserHeadersFilter` (`GlobalFilter`, prioritate maximă) șterge `X-User-Name` și `X-Internal-Key` pe **toate** cererile rutate, inclusiv handshake-ul WebSocket, apoi adaugă `X-User-Name` = `sub` doar dacă există un JWT validat.
- **`/internal/**`:** gateway-ul nu are rută pentru aceste căi, deci răspunde 404, cu sau fără token. În user-service, `InternalKeyFilter` compară `X-Internal-Key` în timp constant și răspunde 401 `INTERNAL_KEY_INVALID`.
- **Erorile 401/403** sunt ProblemDetail JSON (`code: UNAUTHORIZED` / `FORBIDDEN`), iar 401 are și `WWW-Authenticate: Bearer`; motivul exact (lipsă, expirat, semnătură greșită) nu se dezvăluie.
- **Teste:** `GatewaySecurityTests` pornește gateway-ul în fața unui backend care întoarce header-ele primite și verifică toate cazurile de mai sus.

## Consecințe

- **Producție:** se publică doar front-end-ul și gateway-ul (`docker-compose.prod.yml`). `INTERNAL_API_KEY` și `JWT_SECRET` sunt secrete diferite de valorile de dezvoltare.
- **Testare:** testele serviciilor trimit direct header-ul `X-User-Name`. Colecția Postman are un folder pentru apeluri directe pe porturile 8081 și 8082.
- **Limitare:** nu există revocare de token (logout = ștergerea tokenului din client). Evoluție posibilă: RS256 + JWKS și refresh tokens.
