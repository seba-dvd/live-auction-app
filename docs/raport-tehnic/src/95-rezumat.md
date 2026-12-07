# Rezumat {-}

Raportul prezintă proiectarea aplicației **Live Auction App**, o platformă web de licitații în timp real cu monede virtuale, realizată la disciplina Proiect de Software pentru Telecomunicații. Utilizatorii își creează cont, primesc 1000 de monede, creează licitații și licitează, iar toți cei care urmăresc o licitație văd instantaneu ofertele noi și cronometrul. Fondurile se rezervă la licitare și se eliberează la depășire, o ofertă din ultimele 30 de secunde prelungește licitația, iar la final câștigătorul plătește și vânzătorul încasează automat.

Arhitectura are două microservicii Spring Boot în spatele unui API gateway: user-service (conturi, autentificare, portofel) și auction-service (licitații, oferte, notificări prin WebSocket), care comunică prin REST. Datele stau în MySQL, câte o schemă per serviciu, iar conturile folosesc tabelele Spring Security `users` și `authorities`. Ofertele simultane rămân corecte datorită unui lock pesimist pe licitație. Aplicația rulează în containere Docker, cu Docker Compose și integrare continuă.

Echipa de cinci studenți lucrează după Scrum. Raportul descrie metodologia, rolurile, arhitectura, diagramele cazurilor de utilizare și de clase și structura bazei de date.
