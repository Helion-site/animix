---
tags: [animix, mondo, prototipo]
---

# Città Fiera

> [!info] Prototipo
> - **Strade, edifici, parcheggi, verde e acqua** sono quelli veri, presi da **OpenStreetMap** (© OpenStreetMap contributors, licenza ODbL).
> - **NPC, chest e zone** sono il livello di gioco. Sulla mappa non ci sono i nomi dei negozi veri.

Città Fiera è il centro commerciale a nord-ovest di Udine, a Martignacco. Nel gioco ha una delle 3 **palestre boss**. Vedi [[Layout prototipo Minecraft]] e [[Mappa e location]].

![[citta-fiera.png]]

## Com'è fatto

- **Al centro** c'è il **centro commerciale**, con la **galleria** dei negozi e il **cinema**. Attorno ci sono i **parcheggi**.
- **A nord** passa il **Canale Ledra**. Oltre il canale c'è la **Fiera di Udine**, con i padiglioni.
- **A est** c'è il **Parco del Cormor**, con il torrente e il bosco: qui è l'erba alta.
- **A ovest e a sud** ci sono i **campi coltivati**.
- Da est parte la strada per lo **stadio** e il **centro di Udine** (vedi [[Strade tra le zone]]).

## Fuori

| # | Chi o cosa | Dove | Cosa fa |
|---|---|---|---|
| 1 | **Entrata del centro commerciale** | Davanti alla fermata del bus | La porta della galleria: si entra e la mappa diventa solo la galleria |
| 2 | **Fermata Città Fiera** | Il capolinea del bus, davanti all'entrata sud | La fermata del bus del centro commerciale |
| 3 | **Ale**, skater | Nel parcheggio sud | Allenatore: Gabbiano reale, Ratto, Cane randagio. Lv 30-35 |
| 4 | Chest media | Nel Parco del Cormor, vicino al torrente | |
| 5 | Chest media | Alla Fiera di Udine, davanti all'ingresso sud | |
| 6 | Chest piccola | Sulla riva del Canale Ledra | |

**Checo**, il rider delle consegne, non è qui ma sulla strada tra lo stadio e il centro (vedi [[Strade tra le zone]]).

## Dentro: la galleria

![[citta-fiera-galleria.png]]

> [!info] Prototipo
> La galleria è **inventata**: una pianta semplice, nello stesso stile delle scuole. Vedi [[Interni]].

| # | Chi o cosa | Dove | Cosa fa |
|---|---|---|---|
| 1 | **Il Collezionista** | In mezzo alla galleria, accanto alla fontana | **Boss della palestra.** Procione, Macaco, Tigre. Lv 50 |
| 2 | **Sandra**, commessa | Nel suo negozio, "pull e stile" | Il negozio dei **pull** e dell'estetica |
| 3 | Chest grande | Nel cinema, sotto l'ultima fila | 40-50 coin e un uovo |

**Contro il Collezionista** serve una squadra mista:
- contro **procione e macaco**, che sono **Urbani**, funzionano i **Notturni**;
- contro la **tigre**, che è **Erba**, funzionano gli **Insetti**.

Vedi la tabella dei tipi in [[Elenco animali]] e i boss in [[Npc]].

Città Fiera ha 2 piccole, 2 medie e 1 grande. L'altra piccola è nel parcheggio dello stadio (vedi [[Parchi di Udine]] ed [[Economia dei coin]]).

## Animali selvatici

- **Nei parcheggi e attorno ai negozi:** topolino, cornacchia grigia e gabbiano reale.
- **Di notte:** il procione, e molto raramente la iena maculata.
- **Quasi mai:** il macaco, che è epico ed è anche nella squadra del boss.
- **Nel Parco del Cormor:** gli animali dei parchi, nell'erba alta.

L'elenco completo è nell'[[Elenco animali]], colonna **Città Fiera**.

> [!tip] Proposta: la tigre del Collezionista
> La tigre nell'elenco si trova solo **nei parchi, di notte**, quasi mai. Il Collezionista dice di averla presa con i pull, e questo spiega perché ce l'ha lui.

La mappa si rifà con `strumenti/mappa_zone_udine.py`, partendo dai dati in `strumenti/dati/`.

Vedi anche: [[Pasian di Prato]], [[Strade tra le zone]], [[Npc]], [[Palestre]].
