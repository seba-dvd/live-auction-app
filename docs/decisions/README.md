# Decizii de arhitectură (ADR)

Un ADR (Architecture Decision Record) documentează pe scurt o decizie importantă:
- contextul;
- opțiunile analizate;
- decizia luată;
- consecințele ei.

**Statusuri posibile:** `Propus` → `Acceptat` (sau `Respins`) → eventual `Înlocuit de ADR-xxx`.

**Reguli:**
- **Un ADR nou** se adaugă prin PR, copiind [ADR-000-template.md](ADR-000-template.md) cu următorul număr liber.
- **M aprobă** ADR-urile. **Proprietarul** deciziei le finalizează: completează analiza și schimbă statusul.
- **Un ADR acceptat nu se rescrie.** Dacă decizia se schimbă, se scrie un ADR nou care îl înlocuiește.

| ADR | Titlu | Status | Proprietar | Termen |
|---|---|---|---|---|
| [ADR-001](ADR-001-bid-concurrency.md) | Concurența la plasarea ofertelor: `FOR UPDATE` vs. `@Version` | Propus | M | S4 (17.01.2027) |
| [ADR-002](ADR-002-gateway-auth-internal-key.md) | Autentificare la gateway + cheie internă între servicii | Propus | D | S3 (20.12.2026) |
| [ADR-003](ADR-003-rest-clients-stub-profile.md) | Clienți REST (`RestClient` / `@HttpExchange`) și profilul `stub` | Acceptat | M | S3 (20.12.2026) |
| [ADR-004](ADR-004-database-per-service.md) | Database-per-service pe o singură instanță MySQL | Propus | K | S3 (20.12.2026) |
| [ADR-005](ADR-005-arhitectura-simplificata.md) | Arhitectură simplificată: două microservicii și schema Spring Security | Acceptat | D | 07.12.2026 |
| ADR-006 | Alegerea platformei cloud | de scris | R | S3 (20.12.2026) |

ADR-001…004 au fost actualizate pe 07.12.2026 la arhitectura din ADR-005. Erau încă în starea `Propus`, deci se puteau modifica.
