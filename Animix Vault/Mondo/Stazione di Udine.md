---
tags: [animix, mondo, prototipo]
---

# Stazione di Udine

> [!info] Prototipo
> - **Strade, binari, marciapiedi dei treni, pensiline, edifici, alberi, panchine e lampioni** sono quelli veri, presi da **OpenStreetMap** (© OpenStreetMap contributors, licenza ODbL).
> - I **treni**, i **bus** e le **auto** sono disegnati per dare vita alla mappa: non sono dati veri.
> - **NPC, chest e casa di Silvy** sono il livello di gioco. La **casa di Silvy** è in una **posizione inventata**: spostala dove vuoi.

Nel [[Layout prototipo Minecraft]] la stazione è la zona marrone a sud del centro. Da qui parte il **treno per [[Gorizia]]**. A sud ci sono il parco piccolo e la casa di Silvy.

![[parco-stazione.png]]

La mappa è a caselle da **2 metri**: sono le stesse caselle del gioco.

## Com'è fatta

- **Al centro** c'è la **stazione**, con il tetto grigio-ardesia e l'orologio. Davanti c'è il piazzale, sul **Viale Europa Unita**.
- **I binari** vanno da ovest a est. I treni si prendono da 4 marciapiedi, tutti con la linea gialla e le pensiline:
  - il **binario 1**, attaccato alla stazione;
  - i **binari 3 e 4**;
  - i **binari 5 e 6**;
  - i **binari 7 e 8**.
- **Il sottopassaggio** passa sotto i binari. Parte vicino all'autostazione e arriva a **Via della Cernaia**, a sud.
- **A nord** ci sono due posti:
  - l'**autostazione**, con le corsie dei bus sotto le tettoie;
  - **Piazzale D'Annunzio**, con la rotonda e **Porta Aquileia**. Da lì Via Aquileia sale verso il centro.
- **A est** il **cavalcavia** passa sopra i binari.
- **A sud** scorre la **Roggia di Palma**, fino al **Parco Ilaria Alpi e Miran Hrovatin**, che ha l'erba alta.
- **In basso a destra**, vicino alla rotonda di Piazzale Zamberletti, c'è la **casa di Silvy**.

## Personaggi e chest

| # | Chi o cosa | Dove | Cosa fa |
|---|---|---|---|
| 1 | **Nini**, la bigliettaia | Davanti all'ingresso della stazione | Treno per Gorizia: biglietti e abbonamenti |
| 2 | **Fermata dell'autostazione** | Tra le corsie dei bus | La fermata del bus della stazione |
| 3 | Chest piccola | Sul piazzale davanti alla stazione | |
| 4 | **Noemi**, porta a spasso il cane | Sul prato del parco piccolo | Allenatrice: Cane randagio, Merlo, Coccinella. Lv 8-12 |
| 5 | Chest piccola | Nel parco piccolo, vicino alle panchine | |
| 6 | **Casa di Silvy** | Vicino alla rotonda di Piazzale Zamberletti | Silvy parte da qui, con la sua palestra di casa |
| 7 | **Rita**, la signora dei gatti | Su Via Melegnano, vicino a casa di Silvy | Allenatrice: Gatto randagio, Gatto randagio, Topolino. Lv 5-8 |

Sono le stesse cose della mappa di prima, cambia solo il posto preciso:
- **Nini** ora è davanti all'ingresso;
- **Rita** ora è sul marciapiede di Via Melegnano, prima era sul tetto del supermercato.

Le 2 chest piccole fanno parte delle 4 chest di "Stazione di Udine e parchi vicini". Vedi [[Economia dei coin]].

## Animali selvatici

- **Sul piazzale, sui marciapiedi e nei parcheggi:** gli animali delle **stazioni**, come il piccione e il ratto.
- **Di notte, molto raramente:** il leopardo, che è mitico.
- **Nel parco piccolo:** gli animali dei **parchi**, nell'erba alta.

L'elenco completo è nell'[[Elenco animali]].

> [!warning] Attenzione: nel gioco i dettagli si vedono solo nella mappa
> Nel gioco, mentre cammini, il mondo è fatto solo di caselle:
> - i marciapiedi dei treni sono caselle di **piazza**;
> - i binari sono caselle di **binari**.
>
> Treni, pensiline, alberi veri, auto e panchine per ora ci sono solo nella **mappa** (tasto M). Per vederli anche camminando, il gioco deve imparare a disegnarli.

> [!tip] Proposta: dentro la stazione
> Nella mappa, sotto l'elenco, c'è un'idea per l'interno della stazione. Ha l'atrio con il tabellone delle partenze, la biglietteria di Nini, la sala d'attesa, il bar, l'edicola e le scale del sottopassaggio. Serve quando il gioco avrà gli interni.

> [!tip] Proposta: il sottopassaggio di notte
> Il sottopassaggio potrebbe diventare una **zona notturna**: di notte ci girano i ratti e, molto raramente, il leopardo. Oggi la mappa della stazione non ha zone notturne.

## Come si rifà la mappa

- `strumenti/mappa_stazione.py` disegna la mappa partendo da `strumenti/dati/stazione_osm.json`.
- Quel file lo prepara `strumenti/osm_stazione.py` da un download della Overpass API.
- Poi `strumenti/zone_png.py` porta la mappa nel gioco.

Vedi anche: [[Parchi di Udine]], [[Strade tra le zone]], [[Gorizia]], [[Npc]].
