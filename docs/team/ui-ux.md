# Ghid UI/UX: un site care arată gândit de noi

**Pentru cine:** toți, mai ales A (front-end) și oricine face o pagină sau un mesaj de eroare.
**Timp de citit:** 10 minute.

## 1. De ce avem ghidul

Putem folosi asistenți AI. Un site lăsat pe seama lor se recunoaște însă imediat, iar la prezentare contează ce am decis **noi**.

**Semnele unei interfețe generate:**
- carduri identice;
- degradeuri mov-albastru;
- iconițe puse doar ca să umple spațiul;
- texte vagi („Experience seamless bidding”);
- nicio stare de încărcare sau de eroare.

**Regula echipei:** AI-ul poate scrie cod, dar **deciziile de produs și de design le luăm noi**, le notăm și le putem explica. Orice linie din PR-ul tău trebuie să o poți explica la susținere.

## 2. Procesul, pe scurt

1. **Pornești de la poveste.** Fiecare pagină are o poveste în [backlog](../product/backlog.md): cine o folosește, ce vrea să facă, ce l-ar încurca.
2. **Schițezi înainte de cod**, pe hârtie sau în Figma, în 10 minute. Arăți schița la daily și pui o poză în PR. Schițele intră și în prezentare: arată procesul nostru.
3. **Construiești** folosind stilul comun (§3) și componentele existente.
4. **Testezi cu un om** care n-a văzut pagina (§7) și notezi ce l-a încurcat.
5. **Corectezi** și scrii în PR ce ai schimbat după test.

## 3. Stilul comun

Valorile stau în `frontend/src/index.css`, ca variabile CSS. **Nu se scriu culori sau mărimi direct în componente.** A le definește; dacă îți lipsește o valoare, o ceri lui A, nu o inventezi local.

| Element | Regulă |
|---|---|
| Culoare de bază | `--brand` (bleumarin `#1f3a68`): header, butoane principale, linkuri |
| Accent | `--accent` (galben `#f5b700`): **doar** ce e „viu" (oferta nouă, liderul curent, licitația care se încheie curând) |
| Roșu | doar erori și ultimele 30 de secunde ale cronometrului |
| Verde | doar confirmări (ofertă acceptată, alimentare reușită) |
| Text | fără titluri cu majuscule; 2 mărimi de titlu (pagină, secțiune) + textul normal |
| Spațiere | o scară fixă: 4, 8, 16, 24, 40 px |
| Butoane | un singur buton principal pe ecran; restul secundare |
| Iconițe | doar unde ajută (cronometru, monede, notificări), niciodată decorative |

**Nu folosim:**
- un template copiat;
- o bibliotecă UI cu tema implicită neschimbată;
- degradeuri, umbre mari sau animații fără rost.

## 4. Textele: în română, concrete, pentru situația noastră

Textele fac cea mai mare diferență și sunt cel mai ușor de făcut bine.

| În loc de | Scriem |
|---|---|
| „Bid placed successfully" | „Oferta ta de 180 de monede e cea mai mare." |
| „Error 409" | „Nu ai destule monede libere: ai 820, oferta cere 900." |
| „You have been outbid" | „Ana a oferit 190. Mai licitezi?" (cu buton spre licitație) |
| „Auction extended" | „Ofertă în ultimele secunde: licitația s-a prelungit cu 30 s." |
| „No data" | „Nu ai licitat încă. Vezi licitațiile active." |
| „Lorem ipsum", „Product 1" | obiecte reale, cu poze reale: „Aparat foto Zenit E, 1982" |

**Reguli:**
- **Mesajul de eroare se alege după `code`**, nu după `detail` ([api-contracts §10](../api-contracts.md#10-catalogul-codurilor-de-eroare)). Fiecare cod are textul lui în `frontend/src/api/`.
- Sumele se scriu mereu cu unitatea: „1.000 de monede".
- Timpul se afișează relativ când e aproape („se încheie în 2 min"), altfel ca dată și oră locală.
- Utilizatorul e numit cu `displayName`, nu cu username-ul tehnic, acolo unde există.

## 5. Momentele care contează într-o licitație live

Aici se vede dacă interfața a fost gândită. Fiecare moment din tabel trebuie să aibă o reacție vizibilă și să fie verificat în demo.

| Moment | Ce vede utilizatorul |
|---|---|
| Ultimele 30 de secunde | cronometrul devine roșu și mai mare |
| Prelungire (anti-sniping) | anunț scurt cu noul timp; cronometrul nu „sare" fără explicație |
| Ofertă nouă de la altcineva | prețul se actualizează scurt evidențiat; istoricul primește rândul nou sus |
| Ești depășit | notificare cu suma nouă și buton „Licitează din nou" |
| Oferta ta e trimisă | butonul se dezactivează până vine răspunsul (fără dublu-click) |
| Oferta e prea mică | sub câmp apare suma minimă exactă, calculată din preț + increment |
| Licitația se încheie | „S-a încheiat" + câștigătorul și prețul; formularul dispare |
| Ai câștigat sau ai vândut | notificare privată, cu link spre licitație |
| Conexiunea live se pierde | bandă discretă „Reconectare…"; datele se reîncarcă la revenire |

## 6. Stările pe care AI-ul le uită

Fiecare pagină are toate patru (asta cere și A-S4-03):

- **Se încarcă:** schelet sau text scurt, nu un ecran alb.
- **Gol:** propoziție + acțiune („Nu ai licitații. Creează prima licitație").
- **Eroare:** mesajul după `code` + „Încearcă din nou".
- **Nelogat:** pe paginile protejate, trimitere la login și **întoarcere** la pagina cerută după autentificare.

Mai trebuie verificate:
- telefonul (360 px lățime);
- navigarea doar cu tastatura;
- contrastul textului;
- `alt` pe fotografii.

## 7. Testul cu oameni reali (obligatoriu înainte de sprint review)

1. **Cine:** 2–3 colegi de an care nu știu proiectul.
2. **Sarcina:** le dai una singură, fără explicații: „Fă-ți cont, alimentează 500 de monede și licitează la aparatul foto".
3. **Rolul tău:** taci și notezi unde ezită, ce caută și nu găsesc, ce citesc greșit.
4. **După test:** corectezi și treci observațiile într-un tabel „observație → schimbare" în `docs/product/`.

Tabelul acesta e cea mai bună dovadă, în Raport și la prezentare, că interfața e munca noastră.

## 8. Folosirea AI, cinstit

- **Poți cere:** cod pentru o componentă, o explicație, un review.
- **Nu lași pe seama AI-ului:** ce face pagina, textele, culorile, ordinea pașilor, prioritățile.
- **Înainte de PR:** reciți codul generat, scoți ce nu folosești și verifici că respectă §3–§6.
- **Fii deschis:** dacă disciplina cere să menționați unde ați folosit AI, o spuneți deschis. E mai sigur decât să o ascundeți: la susținere vi se cere oricum să explicați codul.

## 9. Lista de verificare pentru un PR de front-end

- [ ] Există o schiță (poză în PR) și povestea din backlog e menționată.
- [ ] Culorile și spațierile vin din variabilele din `index.css`.
- [ ] Textele sunt în română, concrete, iar erorile se aleg după `code`.
- [ ] Pagina are stările: se încarcă, gol, eroare, nelogat.
- [ ] Merge pe 360 px și cu tastatura.
- [ ] Momentele din §5 care țin de pagină sunt tratate.
- [ ] Pot explica fiecare fișier din PR.
