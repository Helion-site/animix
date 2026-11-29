---
tags: [animix, gameplay, economia]
---

# Palestre

Ogni giocatore mette i propri animali a **difendere** una palestra. I difensori producono coin: è la fonte principale di reddito. Vedi [[Economia dei coin]].

## Dove sono

Nel [[Layout prototipo Minecraft]] le palestre sono le torri di end stone. Negli screenshot ne conto circa 16.

- **Palestre di casa (7):** una per giocatore, vicino a casa.
- **Palestre boss (3):** più grosse delle altre. Sono a **Città Fiera**, sul **Castello di Udine** e al **centro di Gorizia**. Le rendono diverse gli **animali** che le difendono.
- **Altre palestre (circa 6):** nelle 3 scuole (Malignani, Zanon e Copernico), allo stadio, nei parchi e a Pasian di Prato.

## Regole

- **All'inizio** ognuno ha solo la sua palestra di casa. Tutte le altre sono **neutrali**: non sono di nessuno e vanno conquistate. Poi i giocatori se le rubano a vicenda.
- **Un solo proprietario** per palestra: tutti i difensori sono suoi.
- **Una palestra è sempre di qualcuno**, anche con 0 difensori. Senza difensori però non guadagna coin, e chi la attacca la conquista senza lottare.
- **Le palestre boss:** una volta conquistate, il boss non torna. Tocca ai giocatori difenderle (vedi [[Npc]]).
- **Al massimo 3 difensori** per palestra. Chi attacca lotta con i suoi 3 animali contro i difensori, come in ogni lotta (vedi [[Lotte]]).
- **La palestra di casa non si perde mai**, ma gli altri possono attaccarla per **rubare i coin** non ritirati.
- **Le lotte** contro i difensori sono **a turni**. I difensori li guida il gioco.

> [!tip] Proposta: chi difende le palestre neutrali
> Le palestre neutrali le difende un **custode**, le palestre boss un **boss** con 3 animali al livello 50. Vedi [[Npc]].

## Stipendio

- **1 coin ogni 15 minuti** per difensore.
- **Tetto di 50 coin al giorno per palestra**: chi ha più palestre guadagna di più.
- **Ritiro manuale**: i coin si ritirano quando vuoi.

### Calcolo

1 coin ogni 15 minuti fa 4 coin l'ora, cioè **96 al giorno** per difensore. Con il tetto a 50:

| Difensori | Tempo per arrivare al tetto di 50 |
|---|---|
| 1 | 12 h 30 min |
| 2 | 6 h 15 min |
| 3 | 4 h 10 min |

> [!info] Cosa vuol dire
> Il tetto conta molto più del ritmo: con 2 difensori una palestra arriva al tetto in circa 6 ore. Siccome il tetto è per palestra, per guadagnare di più bisogna **conquistare più palestre**, non mettere più difensori nella stessa. I difensori in più servono a non perderla.

> [!warning] Attenzione: tanti coin
> Con circa 16 palestre da 50 coin, quando sono tutte occupate entrano fino a **800 coin al giorno** solo dalle palestre. Vedi i conti in [[Economia dei coin]].

## Stanchezza e cibo

- I difensori **si stancano piano piano**.
- **Più un difensore è stanco, più calano il suo Attacco e la sua Velocità**, in percentuale. Vita e Difesa restano uguali. Un difensore stanco resta in palestra, ma perde le lotte più facilmente.
- Il **cibo** lo rimette in forze. **Ogni tipo vuole un cibo diverso**, vedi [[Elenco animali]].
- Oppure il difensore stanco si **cambia** con un altro.

Così le palestre producono coin ma ne consumano una parte: tenere una palestra ha un costo.

> [!info] Quanto calano le statistiche
> - L'**energia** va da 100% a 0% e scende del **2,5% ogni ora**: da piena a zero in 40 ore.
> - **Attacco e Velocità** valgono **30% + 7/10 dell'energia**: a energia piena sono al 100%, a energia zero al 30%. Vita e Difesa non calano.


> [!warning] Attenzione: costo di mantenimento
> Se il cibo per tenere un difensore costa più di quanto il difensore rende, nessuno vuole difendere. Una regola semplice: **il mantenimento non deve superare il 40-50% dello stipendio**. Con 50 coin al giorno vuol dire al massimo 20-25 coin di cibo al giorno per palestra.

```mermaid
stateDiagram-v2
    [*] --> InDifesa: piazzato in palestra
    InDifesa --> InDifesa: si stanca (statistiche giù)
    InDifesa --> InDifesa: mangia (statistiche su)
    InDifesa --> Sconfitto: un altro giocatore vince
    InDifesa --> [*]: il proprietario lo cambia
    Sconfitto --> [*]: torna dal giocatore
```

## Offline e furti

- Come negli idle game, l'incasso offline **si ferma al tetto** e non accumula oltre.
- Una palestra si può attaccare **subito**, anche se il proprietario è offline.
- Dopo la conquista **non c'è protezione**: la palestra si può riprendere subito.
- Se ti rubano una palestra, **perdi i coin non ritirati**.

Per questo conviene ritirare spesso, soprattutto prima di andare a dormire. Vedi [[Riferimenti Pokémon GO e idle]].

Vedi anche: [[Giocatori]], [[Domande aperte]].
