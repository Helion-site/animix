---
tags: [animix, design]
---

# Concept

Un gioco in stile Pokémon, ma con **animali**.

| Aspetto | Decisione |
|---|---|
| Mappa | Udine con alcune zone vicine, più Gorizia. Vedi [[Mappa e location]] |
| Spostamenti | Si parte da casa propria. A piedi sulle strade, oppure bus e treno con l'abbonamento |
| Posizione | **Solo nel gioco**: ci si muove toccando lo schermo, il GPS non serve. Non è come Pokémon GO |
| Valuta | I **coin**, vedi [[Economia dei coin]] |
| Location | Ogni location ha animali di un tipo diverso: acqua in piscina, erba al parco. Vedi [[Animali e catture]] |
| Negozi | Si fanno i **pull** per ottenere animali rari e forti. Vedi [[Negozio e oggetti]] |
| Palestre | Ogni giocatore mette i propri animali a difenderle e ne ricava coin. Vedi [[Palestre]] |
| Allenatori | Hanno un livello; ogni 10 livelli si sceglie un'abilità. Vedi [[Allenatori e abilità]] |
| Giocatori | Pensato per 7 persone, vedi [[Giocatori]] |
| Grafica | 2.5D con profondità come nei Pokémon, texture pixelate |
| Piattaforma | **Telefono Android** |
| Linguaggio | Kotlin, vedi [[Stack Kotlin e grafica 2.5D]] |

## Ciclo di gioco

```mermaid
flowchart LR
    E[Esplora una location] --> I[Incontro con un animale<br/>livello in base alla rarità]
    I --> C[Cattura<br/>torna a Lv 1/50]
    C --> A[Allena e sali di livello]
    A --> P[Difendi una palestra]
    P --> K((Coin))
    E -->|chest| K
    M[Missioni giornaliere] --> K
    K --> N[Negozio:<br/>cibo, cure, pull]
    N --> A
    N -->|cibo per i difensori| P
```

Il cibo per i difensori chiude il cerchio: le palestre producono coin, ma per tenerle bisogna spenderne una parte. Vedi [[Economia dei coin]].
