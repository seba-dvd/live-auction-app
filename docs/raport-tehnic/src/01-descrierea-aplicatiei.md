<!-- Responsabil: A (Product Owner). Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Descrierea aplicației

**Live Auction App** este o platformă web de licitații în timp real, în care plățile se fac cu **monede virtuale**. Un utilizator nou primește 1000 de monede, poate vinde obiecte prin licitație și poate licita la licitațiile altora. Cei care urmăresc o licitație văd instantaneu ofertele noi și cronometrul, fără să reîncarce pagina.

Funcționalitățile principale sunt:
- înregistrarea și autentificarea cu username și parolă;
- portofelul, cu sold, sumă rezervată și istoricul tranzacțiilor;
- crearea și răsfoirea licitațiilor, cu până la cinci fotografii;
- licitarea live: oferta rezervă suma în portofel, iar depășirea o eliberează;
- anti-sniping: o ofertă din ultimele 30 de secunde prelungește licitația cu 30 de secunde;
- închiderea automată: câștigătorul plătește, iar vânzătorul încasează.

Tabelul: Cerințele disciplinei și modul în care sunt acoperite

| Cerință | Soluție |
|---|---|
| Minimum două microservicii Spring Boot, comunicare REST | user-service și auction-service, în spatele unui api-gateway |
| Bază de date SQL | MySQL 8.4, câte o schemă pentru fiecare serviciu |
| Docker, Docker Compose, cloud | o imagine Docker per componentă, cinci containere, o mașină virtuală în cloud |
| Testare | colecție Postman și front-end React |
| Metodologie, roluri, diagrame | capitolele 2, 3, 5, 6 și 7 |
