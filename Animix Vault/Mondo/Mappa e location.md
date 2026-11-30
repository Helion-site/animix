---
tags: [animix, mondo]
---

# Mappa e location

La mappa ha due zone: **Udine** con i dintorni e **Gorizia**. Le location sono 4, prese da posti reali. Come sono disposte e collegate è nel [[Layout prototipo Minecraft]]. Le strade vere tra le zone di Udine sono in [[Strade tra le zone]].

Ogni giocatore **parte da casa propria**.

> [!important] Non è come Pokémon GO
> La posizione nel gioco **non dipende in nessun modo** da dove sei davvero. Ci si muove toccando lo schermo e il gioco non usa il GPS: Udine e Gorizia sono solo l'ambientazione.

## Cartina

In un angolo dello schermo c'è sempre una **piccola cartina**. Se la tocchi, si apre grande e mostra la cartina reale della zona con:
- un **punto** dove sei tu;
- le **zone esplorabili** e i **percorsi** evidenziati;
- la scheda **Animali della zona**: quali animali si trovano dove sei, con rarità e se escono di giorno o di notte. Quelli che hai già catturato si vedono con nome e immagine, gli altri come sagoma nera.

> [!tip] Proposta: cosa mostrare sulla cartina
> - Le zone colorate in base al tipo di animali (acqua in blu, erba in verde, ecc.).
> - Palestre e negozi, con il nome di chi tiene la palestra.
> - Le chest **già trovate** e non quelle ancora da trovare, altrimenti esplorare non serve più. Vedi [[Economia dei coin]].

> [!warning] Attenzione: Google Maps
> Gli screenshot qui sotto vanno bene come riferimento per progettare, ma **non si possono mettere nel gioco**: i termini di Google Maps non permettono di usare le sue immagini in un gioco distribuito. Per il gioco si può usare **OpenStreetMap**, che è gratuito e richiede solo di scrivere "© OpenStreetMap contributors". Dai dati OSM si può anche disegnare una cartina in stile pixel, coerente con la grafica. Vedi [[Stack Kotlin e grafica 2.5D]].

---

## 1. Udine centro

![[mappa-udine-centro.webp]]

- La zona dentro la **circonvallazione** (Viale Trieste, Viale Volontari, Via Marangoni e gli altri viali). L'anello è un confine naturale per la location.
- Luoghi visibili: Piazza della Libertà, Piazza Matteotti, **Parco Moretti**, il Visionario e la **stazione** a sud.
- Nel gioco: il **Castello di Udine** con una palestra boss, e la stazione con il treno per Gorizia.
- La mappa a tile del centro e del Castello, fatta con le strade vere, è in [[Udine centro e Castello]].

## 2. Pasian di Prato

![[mappa-pasian-di-prato.png]]

- Paese a ovest di Udine, attraversato dalla SP52, con Santa Caterina a sud-est.
- Luoghi visibili: **Parco Missio** e molta campagna aperta attorno.
- Nel gioco: qui c'è la **piscina**, il posto degli animali acqua, con la palestra di Erika e la casa di Roma.
- La mappa a tile, fatta con le strade vere, è in [[Pasian di Prato]].

## 3. Città Fiera (Martignacco)

![[mappa-citta-fiera.png]]

- Il centro commerciale, con Conforama, Leroy Merlin, Norauto e KFC.
- A nord passa il **Canale Ledra-Tagliamento** e a sud-est c'è un torrente.
- Nel gioco: una **palestra boss**, con il Collezionista nella galleria.
- La mappa a tile, fatta con le strade vere, è in [[Città Fiera]].

## 4. Gorizia

![[mappa-gorizia.png]]

- Il centro di Gorizia, con Via Duca d'Aosta, Via Aquileia e la stazione **Gorizia Centrale**.
- Luoghi visibili: **Parco della Rimembranza** e il fiume **Isonzo** in alto a sinistra.
- Nel gioco: una **palestra boss** al centro, la stazione con il treno per Udine e la casa di Blaze, Maren e Shay.
- Le mappe a tile di Gorizia, fatte con le strade vere, sono in [[Gorizia]]. I parchi di Udine sono in [[Parchi di Udine]], la stazione in [[Stazione di Udine]]. Le scuole, il centro commerciale e le case hanno un interno: vedi [[Interni]].

In ogni zona si può camminare solo nelle parti che servono: i posti con le cose del gioco, i parchi veri e le strade tra le zone. Il resto è chiuso, con la staccionata. Le parti aperte le calcola `strumenti/zone_aperte.py`; poi Claude le ha ritoccate a mano zona per zona, in `strumenti/ritocchi_zone.py`.

---

## Animali per location

Quali animali si trovano in ogni zona è nell'[[Elenco animali]], nella colonna **Dove**. In breve:

| Location | Tipi che si trovano di più |
|---|---|
| Udine centro e Castello | Urbano, Volante, Notturno, Montagna (sulla collina del Castello) |
| Pasian di Prato | Acqua (piscina), Erba, Insetto, Notturno |
| Città Fiera | Urbano |
| Gorizia | Acqua, Erba, Montagna. Animali che ci sono **solo lì**, come lontra, cervo e sciacallo dorato, e rarissimi lupo e orso bruno |

> [!tip] Proposta: negozio
> Città Fiera è davvero un centro commerciale, quindi è il posto naturale per il negozio dei pull.

## Spostarsi

- **A piedi**, solo sulle strade.
- **Bus:** viaggio rapido tra le fermate.
- **Treno:** viaggio rapido tra la stazione di Udine e quella di Gorizia. Tra le due zone non c'è una strada, quindi è l'unico modo per passare dall'una all'altra.

Per bus e treno si compra un **abbonamento** che dura **5 giorni**. Senza abbonamento si paga un **biglietto a ogni viaggio**, ma costa di più. Vedi [[Negozio e oggetti]].

Vedi anche: [[Layout prototipo Minecraft]], [[Animali e catture]].
