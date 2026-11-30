---
tags: [animix, mondo, prototipo]
---

# Layout prototipo (Minecraft)

Bozza della mappa costruita in Minecraft su un mondo piatto. Ogni blocco è un luogo del gioco.

![[layout-minecraft-prospettiva.webp]]

![[layout-minecraft-dall-alto.webp]]

## Legenda

| Blocco | Significato |
|---|---|
| Roccia grigia | **Strade**: i giocatori possono camminare solo qui. Le strade vere sono in [[Strade tra le zone]] |
| Verde lime | **Parchi** |
| Torri di end stone | **Palestre**. Le 3 più grosse sono **palestre boss** |
| Bianco | **Case dei giocatori** e, vicino al centro di Udine, le **scuole**. Ogni casa e ogni scuola ha una palestra |
| Rosso | **Città Fiera** |
| Nero | **Centro città** |
| Marrone | **Stazione** dei treni |
| Cemento grigio con una torre boss sopra | **Castello di Udine** |
| Blu | **Piscina** di Pasian di Prato |
| Sculk sensor | **Fermate del bus** |

## Le due zone

- **A sinistra: Udine**, con il centro, il castello, la stazione, Città Fiera e Pasian di Prato.
- **A destra: Gorizia**, con il centro, la stazione e un parco.

Le zone sono messe più o meno come nella realtà: Città Fiera a nord-ovest, Pasian di Prato sotto Città Fiera, la stazione a sud del centro e Gorizia a est.

> [!info] Dettagli presi dagli screenshot
> Le due tabelle qui sotto le ho ricavate guardando gli screenshot. Controlla che siano giuste.

### Udine

| Zona | Cosa c'è |
|---|---|
| Città Fiera (rosso, in alto a sinistra) | Palestra boss, fermata del bus (vedi [[Città Fiera]]). Lungo la strada verso il centro c'è lo **stadio** con una palestra (vedi [[Parchi di Udine]]) |
| Pasian di Prato (in fondo alla strada verso ovest) | Piscina, casa di **Roma** con palestra, fermata del bus (vedi [[Pasian di Prato]]) |
| Centro (nero) | Attaccato c'è il **Castello di Udine** con la palestra boss. Attorno ci sono 3 scuole, ognuna con una palestra: **Malignani** (a nord-ovest, sopra), **Zanon** (a nord-ovest, sotto) e **Copernico** (a est) |
| Stazione (marrone, a sud del centro) | Treno per Gorizia, fermata del bus. A sud c'è un parco piccolo (vedi [[Stazione di Udine]]) |
| Parco grande (a ovest della stazione): **Parco Moretti** | Casa di **Endy** sopra il parco e casa di **Xenom** sotto, ognuna con la sua palestra. Fermata del bus |
| Sud-est (in fondo alla strada che parte dalla stazione) | Casa di **Silvy**, la più in basso, con palestra e fermata del bus |

### Gorizia

| Zona | Cosa c'è |
|---|---|
| Stazione (marrone, a ovest) | Treno per Udine, fermata del bus |
| Centro (nero, a est) | Palestra boss |
| Parco (a nord dell'incrocio) | Una palestra |
| Casa (bianca, a sud dell'incrocio) | Casa di **Blaze, Maren e Shay**, che vivono assieme. Ha 3 palestre, una per ciascuno |

## Spostarsi

- **Ogni giocatore parte da casa propria.**
- **A piedi:** sempre possibile, ma solo sulle strade.
- **Bus:** viaggio rapido da una fermata all'altra.
- **Treno:** viaggio rapido tra la stazione di Udine e quella di Gorizia.

Per bus e treno si compra un **abbonamento**, che dura **5 giorni**. Senza abbonamento si paga un **biglietto a ogni viaggio**, ma costa di più. Vedi [[Negozio e oggetti]].

```mermaid
flowchart LR
    subgraph Udine
        CF[Città Fiera<br/>palestra boss]
        PP[Pasian di Prato<br/>piscina]
        C[Centro]
        CA[Castello<br/>palestra boss]
        SU[Stazione]
        CF --- C
        PP --- C
        C --- CA
        C --- SU
    end
    subgraph Gorizia
        SG[Stazione]
        CG[Centro<br/>palestra boss]
        SG --- CG
    end
    SU <-. treno .-> SG
```

> [!info] Udine e Gorizia
> Tra le due zone non c'è una strada: ci si va solo in treno. Chi abita a Gorizia senza abbonamento paga il biglietto a ogni viaggio.

> [!info] Solo una guida
> Il prototipo Minecraft serve a sapere **dove sono i posti e come sono collegati**. Il mondo del gioco **non lo copia blocco per blocco**: forme, distanze e dettagli si disegnano liberamente. Vedi [[Stack Kotlin e grafica 2.5D]].

Vedi anche: [[Mappa e location]], [[Palestre]].
