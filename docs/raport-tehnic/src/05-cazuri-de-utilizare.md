<!-- Responsabil: A (Product Owner). Sursa: docs/uml/use-case.puml. Versiunea 3 (07.12.2026): scurtată la 8–12 pagini. -->

# Diagrama cazurilor de utilizare

Diagrama folosește notația din curs [1]: actorii stau în afara chenarului sistemului, asocierile sunt linii simple, iar relațiile `<<include>>` și `<<extend>>` sunt săgeți punctate.

![Diagrama cazurilor de utilizare](../../diagrams/png/use-case.png)

**Actorii.** *Vizitatorul* răsfoiește și urmărește licitațiile, își creează cont și se autentifică. *Utilizatorul autentificat* este o specializare a vizitatorului, iar *Licitantul* și *Vânzătorul* sunt specializări ale utilizatorului autentificat: un cont poate și vinde, și licita. *Planificatorul* este ceasul serverului, care pornește și închide licitațiile.

**Relațiile dintre cazuri:**
- „Plasare ofertă” include „Rezervare fonduri”, iar „Prelungire anti-sniping” o extinde, dacă oferta vine în ultimele 30 de secunde;
- „Încărcare fotografii” extinde „Creare licitație”, dacă vânzătorul adaugă fotografii;
- „Închidere licitație” include „Decontare”: câștigătorul plătește, iar vânzătorul încasează.
