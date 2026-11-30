---
tags: [animix, mondo, prototipo]
---

# Interni

Alcuni edifici hanno un **interno**: le 3 scuole, il centro commerciale di Città Fiera e le case dei giocatori.

## Come funziona

- **Entrare:** fuori c'è una **porta**, con la freccia gialla. Si entra toccandola, o con "!" quando sei vicino.
- **Dentro** la mappa cambia del tutto: diventa solo l'edificio, con il suo cortile o giardino. La città non c'è più.
- **I piani** delle scuole sono zone diverse, collegate dalle **scale**: ogni scala dice dove porta ("Scale A: su, piano 2").
- **Uscire:** dalla porta d'uscita, oppure camminando fino al bordo della mappa. Si torna fuori, davanti alla porta, e la città si ricarica.
- **Dentro gli edifici non ci sono animali selvatici**, tranne nel verde (per esempio il parco del Copernico).
- La **mappa** (tasto M) mostra la pianta dell'edificio, con il punto dove sei.

| Edificio | Dove sta la porta | Dentro |
|---|---|---|
| [[Copernico]] | [[Udine centro e Castello\|Udine centro]], a nord-est | 3 piani, Stella all'ultimo piano |
| [[Zanon]] | Udine centro, a ovest | 3 piani, Gigi in aula magna |
| [[Malignani]] | Udine centro, a ovest | Sotterraneo e 2 piani, Volt nel sotterraneo |
| [[Città Fiera]] | Davanti alla fermata del bus | La galleria: il Collezionista, Sandra e il cinema |
| Case dei giocatori | Accanto alla cassetta della posta di ogni casa | La casa |

## La casa

![[casa-interno.png]]

Tutte le case hanno la **stessa pianta**: giardino, ingresso, camera, bagno, cucina, soggiorno e ripostiglio. Blaze, Maren e Shay hanno una casa sola, a Gorizia.

> [!tip] Proposta: cosa fare in casa
> Per ora la casa è vuota. Si potrebbe:
> - dormire nel letto per far passare la notte;
> - tenere in casa gli animali che non sono in squadra;
> - avere una pianta diversa per ogni giocatore.

## Com'è fatto

- Gli interni li prepara `strumenti/interni.py`. Le scuole vengono dalle piante di `strumenti/mappe_scuole.py`, la casa e la galleria sono piante nuove nello stesso stile.
- Le caselle sono da **mezzo metro**. I muri della pianta diventano file di caselle-muro, e le porte delle stanze diventano varchi.
- Le porte, fuori e dentro, le collega `strumenti/zone_png.py`, che porta tutto nel gioco.

Vedi anche: [[Mappa e location]], [[Palestre]], [[Npc]].
