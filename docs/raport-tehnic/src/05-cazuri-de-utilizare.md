<!-- Responsabil: A (Product Owner). Cerința (d): diagrama use case. Sursă: docs/uml/use-case.puml. Versiunea 2 (07.12.2026). -->

# Diagrama cazurilor de utilizare

Diagrama folosește notația din curs [1]: actorii stau în afara dreptunghiului sistemului, asocierile dintre actori și cazurile de utilizare sunt linii simple, generalizarea actorilor are triunghiul gol spre actorul general, iar relațiile `<<include>>` și `<<extend>>` sunt săgeți punctate.

![Diagrama cazurilor de utilizare](../../diagrams/png/use-case.png)

## Actori

Tabelul: Actorii sistemului

| Actor | Descriere |
|---|---|
| Vizitator | persoană neautentificată; răsfoiește și urmărește licitațiile, își creează cont și se autentifică |
| Utilizator autentificat | specializare a vizitatorului; își gestionează profilul și portofelul și primește notificări private |
| Licitant | utilizator autentificat care plasează oferte |
| Vânzător | utilizator autentificat care creează licitații |
| Planificator | actor de sistem (ceasul serverului) care pornește și închide licitațiile |

Licitantul și vânzătorul sunt roluri ale aceluiași cont: un utilizator poate vinde un obiect și poate licita la licitațiile altora.

## Relații între cazurile de utilizare

- **„Plasare ofertă” include „Rezervare fonduri”:** o ofertă nu este acceptată fără rezervarea sumei.
- **„Prelungire anti-sniping” extinde „Plasare ofertă”**, doar dacă oferta vine în ultimele 30 de secunde.
- **„Încărcare fotografii” extinde „Creare licitație”**, doar dacă vânzătorul adaugă fotografii.
- **„Închidere licitație” include „Decontare”:** câștigătorul plătește, iar vânzătorul încasează.

## Descrierea cazurilor principale

Tabelul: Cazul de utilizare „Plasare ofertă”

| Element | Descriere |
|---|---|
| Actor principal | Licitant |
| Precondiții | licitantul este autentificat; licitația este activă; licitantul nu este vânzătorul |
| Flux principal | 1. Licitantul vede suma minimă și introduce o ofertă. 2. Sistemul verifică suma și rezervă fondurile. 3. Sistemul actualizează prețul și liderul și aplică anti-sniping. 4. Toți cei care urmăresc licitația văd noua ofertă, iar fostul lider primește „Ai fost depășit”. |
| Fluxuri alternative | 2a. Suma este sub minim: „Oferta minimă este X”. 2b. Fondurile nu ajung: „Fonduri insuficiente”. 2c. Licitația s-a încheiat între timp: „Licitația nu mai este activă”. |
| Postcondiții | licitantul este lider și suma lui este rezervată; rezervarea fostului lider este eliberată |

Tabelul: Cazul de utilizare „Închidere licitație”

| Element | Descriere |
|---|---|
| Actor principal | Planificator |
| Precondiții | licitația este activă, iar timpul ei a expirat |
| Flux principal | 1. Planificatorul blochează licitația și verifică din nou timpul. 2. Marchează licitația ca încheiată, cu câștigătorul și prețul final. 3. Cere decontarea: câștigătorul plătește, vânzătorul încasează, celelalte rezervări se eliberează. 4. Utilizatorii sunt notificați. |
| Fluxuri alternative | 1a. Licitația a fost prelungită între timp: rămâne activă. 3a. Nu există oferte: licitația se încheie fără câștigător și fără mișcări de bani. 3b. user-service nu răspunde: decontarea se reia automat la fiecare secundă. |
| Postcondiții | licitația este încheiată și decontată o singură dată |
