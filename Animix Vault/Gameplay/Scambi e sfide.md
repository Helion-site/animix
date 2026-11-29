---
tags: [animix, gameplay]
---

# Scambi e sfide

Quando due giocatori sono **online nello stesso posto** possono **scambiarsi** animali e coin, oppure **sfidarsi** in una lotta.

> [!tip] Proposta: cosa vuol dire "stesso posto"
> A meno di **30 metri** di distanza nel gioco, cioè sulla stessa strada, nello stesso parco o nello stesso edificio. Quando succede, a tutti e due arriva una notifica (vedi [[Notifiche]]).

## Scambi

- Si possono scambiare **animali** e **coin**, anche insieme: per esempio un raro più 100 coin per un epico.
- Gli animali che stanno difendendo una palestra non si possono scambiare.
- Tutti e due mettono quello che danno, vedono il **riepilogo** e confermano. Lo scambio avviene solo se confermano **tutti e due**.

> [!tip] Proposta
> - L'animale scambiato tiene livello e attacchi. Gli accessori invece tornano al vecchio proprietario.
> - Gli scambi di leggendari e mitici finiscono sul giornale dell'edicolante (vedi [[Npc]]).
> - Lo scambio lo fa una sola funzione nel database: o passa tutto, o niente. Così nessuno può ricevere senza dare. Vedi [[Stack Kotlin e grafica 2.5D]].

## Sfide

Una sfida è una lotta 3 contro 3 come le altre (vedi [[Lotte]]), ma l'avversario è un **giocatore vero**. Per questo **non si vedono le intenzioni** dell'avversario, e la lotta cambia un po'.

> [!tip] Proposta: le differenze
> 1. **Si sceglie nello stesso momento.** Tutti e due scelgono l'azione entro **20 secondi** senza vedere quella dell'altro. Poi le scelte si scoprono e il turno si gioca con le regole normali: prima cambi, oggetti e mosse di Supporto, poi gli attacchi in ordine di Velocità.
> 2. **Cosa si vede:** PV, segni e soprattutto il **Fiato** dell'avversario. Se ha 5 Fiato può usare una firma: ti conviene difenderti? Ma se lui invece prepara un segno, hai sprecato un turno. È qui che nasce la strategia.
> 3. **Le firme che si preparano** (⏳, come Valanga e Tempesta artica) si vedono ancora: chi le prepara rischia di essere stordito.
> 4. **Si vedono i 3 animali** dell'avversario fin dall'inizio, e i loro attacchi sono quelli delle [[Schede animali]].
> 5. **QTE:** ognuno fa i suoi (vedi [[Quick time event]]).
> 6. **Tempo scaduto:** se non scegli in 20 secondi, il tuo animale usa l'attacco base.
> 7. **Connessione persa:** 30 secondi per tornare, poi la sfida è persa.

> [!tip] Proposta: premi
> - Le sfide danno **esperienza** come le altre lotte, ma solo per le prime **3 sfide al giorno** con la stessa persona: così non conviene sfidarsi all'infinito tra amici per salire di livello.
> - **Niente coin** di base. Se tutti e due sono d'accordo, prima della sfida si può mettere in palio una **posta di coin**: chi vince la prende tutta.

Vedi anche: [[Lotte]], [[Giocatori]], [[Notifiche]].
