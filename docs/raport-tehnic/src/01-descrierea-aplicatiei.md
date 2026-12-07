<!-- Responsabil: A (Product Owner). Versiunea 2 (07.12.2026): scurtată după observațiile coordonatorului. -->

# Descrierea aplicației

**Live Auction App** este o platformă web de licitații în timp real, în care toate plățile se fac cu **monede virtuale**. Orice utilizator înregistrat poate vinde obiecte prin licitație și poate licita la licitațiile altora. Toți cei care urmăresc o licitație văd instantaneu fiecare ofertă nouă și cronometrul, fără să reîncarce pagina.

**De ce această temă:** pe lângă cerințele disciplinei, o licitație live ridică probleme tehnice reale:
- **concurența:** mai mulți utilizatori licitează în aceeași secundă, dar o singură ofertă poate deveni lider;
- **corectitudinea banilor:** nicio ofertă acceptată nu depășește fondurile disponibile, iar decontarea se face o singură dată;
- **timpul:** o ofertă din ultimele 30 de secunde prelungește licitația (anti-sniping), iar cronometrele urmează ceasul serverului.

## Funcționalități

Prioritățile folosesc metoda MoSCoW: **Must** (necesară), **Should** (importantă) și **Could** (dacă rămâne timp). Poveștile utilizator complete, cu criteriile de acceptanță, sunt în backlog-ul produsului.

Tabelul: Funcționalitățile aplicației

| Funcționalitate | Descriere | Prioritate |
|---|---|---|
| Înregistrare și autentificare | cont nou cu 1000 de monede bonus; autentificare cu username și parolă | Must |
| Portofel | sold, sumă rezervată, sumă disponibilă și istoricul tranzacțiilor | Must |
| Creare și răsfoire licitații | titlu, descriere, preț de pornire, increment minim, început și sfârșit; liste după stare | Must |
| Licitare live | ofertă minimă calculată automat; prețul, istoricul și cronometrul se actualizează instantaneu | Must |
| Rezervarea fondurilor | oferta rezervă suma, iar depășirea o eliberează | Must |
| Anti-sniping | o ofertă în ultimele 30 de secunde prelungește licitația cu 30 de secunde | Must |
| Închidere automată | câștigătorul plătește, vânzătorul încasează, celelalte rezervări se eliberează | Must |
| Fotografii | până la 5 fotografii per licitație | Should |
| Notificări private | „Ai fost depășit”, „Ai câștigat”, „Licitația ta s-a vândut” | Should |
| Liste personale, alimentare demo | licitațiile și ofertele mele; alimentarea portofelului pentru testare | Should |
| Profil, căutare | editarea profilului, căutarea după titlu | Could |

## Cerințele disciplinei

Tabelul: Cerințele disciplinei și modul în care sunt acoperite

| Cerință | Soluție | Capitol |
|---|---|---|
| Cel puțin două microservicii Spring Boot | user-service și auction-service, în spatele unui api-gateway | 4 |
| Comunicare REST între microservicii | auction-service apelează user-service pentru rezervarea și decontarea fondurilor | 4 |
| Bază de date SQL | MySQL 8.4, câte o schemă per serviciu; conturile în tabelele Spring Security `users` și `authorities` | 7 |
| Docker, Docker Compose, cloud | o imagine Docker per componentă, Docker Compose cu cinci containere, implementare în cloud | 4 |
| Testare cu Postman sau front-end | colecție Postman cu aserțiuni și front-end React | 4 |
| Metodologie, roluri, diagrame | Scrum; cinci roluri; diagramele cazurilor de utilizare, de clase și ale bazei de date | 2, 3, 5–7 |
