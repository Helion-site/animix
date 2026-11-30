---
tags: [animix, economia]
---

# Economia dei coin

## Principio

> [!important] Regola d'oro
> Se i coin entrano più di quanto escono, c'è **inflazione**.
> - **Cibo e cure** sono il motore: si consumano e vanno ricomprati.
> - **Gli ampliamenti** si pagano una volta sola.
> - Il **cibo per i difensori** lega le spese al guadagno dalle palestre: più palestre hai, più cibo ti serve.

```mermaid
flowchart LR
    subgraph Entrate
        P[Palestre<br/>stipendio]
        C[Chest<br/>una volta per giocatore]
        M[Missioni<br/>giornaliere]
    end
    subgraph Uscite
        F[Cibo e cure<br/>si ricomprano]
        U[Pull<br/>50 coin]
        A[Ampliamenti<br/>una volta sola]
        E[Estetica]
        T[Abbonamenti e biglietti<br/>bus e treno]
    end
    P --> W((Coin del<br/>giocatore))
    C --> W
    M --> W
    W --> F
    W --> U
    W --> A
    W --> E
    W --> T
```

## Fonti di coin

1. **Palestre con stipendio:** coin per ogni difensore, con un tetto di 50 al giorno **per palestra** e ritiro manuale. Vedi [[Palestre]].
2. **Esplorazione e chest:** esplorando il mondo si trovano chest, e ogni chest si apre **una volta sola per giocatore**.
3. **Missioni giornaliere:** 3 al giorno, circa 30 coin in tutto. Vedi [[Missioni giornaliere]].

> [!info] Le chest non creano inflazione
> Ogni chest paga una volta sola, quindi le chest danno una spinta all'inizio e poi finiscono. Sono perfette per i primi giorni, ma non vanno contate nel guadagno di lungo periodo.

## Chest

> [!tip] Proposta: 31 chest in tutto
> | Chest | Contenuto | Quante |
> |---|---|---|
> | Piccola | 5-10 coin, e il 10% delle volte un oggetto base a caso | 18 |
> | Media | 15-20 coin, e il 15% delle volte un oggetto base a caso | 10 |
> | Grande | 40-50 coin e un uovo (comune, non comune o raro) | 3 |
>
> | Zona | Piccole | Medie | Grandi |
> |---|---|---|---|
> | Udine centro | 2 | 3 | 1, sul Castello |
> | Stazione di Udine e parchi vicini | 3 | 1 | |
> | Città Fiera | 2 | 2 | 1 |
> | Pasian di Prato | 2 | 2 | |
> | Gorizia | 3 | 2 | 1 |
> | Strade tra le zone | 6 | | |
>
> Ogni giocatore può raccogliere dalle chest **tra 360 e 530 coin**, cioè 7-10 pull, più qualche oggetto e 3 uova. Una chest grande a Gorizia dà a chi abita a Udine un motivo per prendere il treno.
>
> Le chest di Udine centro, tranne la grande del Castello, sono tutte nelle scuole: al Copernico 2 piccole e 1 media, allo Zanon 1 media, al Malignani 1 media. Anche Zanon e Malignani hanno una piccola ciascuno, presa da quelle delle strade. Vedi [[Copernico]], [[Zanon]] e [[Malignani]].
>
> Le altre chest sono nelle mappe di [[Parchi di Udine]], [[Stazione di Udine]], [[Pasian di Prato]], [[Città Fiera]] e [[Gorizia]]. Una piccola di Città Fiera è allo stadio. Le 4 piccole rimaste delle strade sono in [[Strade tra le zone]].

Gli **oggetti base** sono crocchette, cibo per tipo, miele, brodo caldo e sciroppo: uno a caso. Le probabilità sono in [[Probabilità]].

## Numeri di partenza (da testare)

| Voce | Valore |
|---|---|
| Stipendio | 1 coin ogni 15 minuti per difensore |
| Tetto palestre | 50 coin al giorno **per palestra** |
| Missioni | circa 30 coin al giorno |
| Pull | 50 coin, 480 per 10 pull |
| Uovo | 300 coin |

### Esempi di bilancio giornaliero

> [!tip] Proposta: esempi con ipotesi esplicite
> Un difensore perde il 60% di energia al giorno, quindi mangia circa 0,6 porzioni del suo cibo: 9 coin al giorno.
>
> **Solo la palestra di casa, 2 difensori:**
>
> | | Coin al giorno |
> |---|---|
> | Palestra | +50 |
> | Missioni | +30 |
> | Cibo, 2 difensori × 9 | −18 |
> | Cure | −10 |
> | **Netto** | **+52** |
>
> Circa un pull al giorno.
>
> **3 palestre, 2 difensori ciascuna:**
>
> | | Coin al giorno |
> |---|---|
> | Palestre, 3 × 50 | +150 |
> | Missioni | +30 |
> | Cibo, 6 difensori × 9 | −54 |
> | Cure | −10 |
> | **Netto** | **+116** |
>
> Circa 2 pull al giorno. Con più palestre si guadagna di più, ma anche il cibo cresce.

### Tutto il gruppo

> [!warning] Attenzione: con il tetto per palestra entrano molti più coin
> Se tutte le circa 16 palestre sono occupate:
> - **800 coin al giorno** dalle palestre (16 × 50);
> - circa **210** dalle missioni (7 × 30);
> - in tutto circa **1.000 coin al giorno**, cioè **7.000 a settimana**.
>
> Se ognuno spende metà in cibo, cure e biglietti, restano circa 3.500 coin a settimana: **70 pull a settimana** per il gruppo. Con le probabilità dei pull (vedi [[Negozio e oggetti]]), per tutto il gruppo vuol dire circa:
> - 2 rari a settimana;
> - un epico ogni 2 settimane;
> - un leggendario ogni 6 settimane;
> - un mitico ogni 7 mesi.

> [!tip] Proposta: tenere traccia
> Salvare ogni giorno i coin entrati, i coin usciti e il totale in circolazione. Con 7 giocatori basta un grafico per vedere subito se c'è inflazione. Se entrano troppi coin, le leve più semplici sono:
> - alzare il prezzo del pull, per esempio a 100, oppure abbassare ancora le probabilità;
> - abbassare il tetto delle palestre neutrali, lasciando 50 solo a quelle di casa e alle boss.

## Spese

Il listino completo è in [[Negozio e oggetti]].

Vedi anche: [[Riferimenti Pokémon GO e idle]].
