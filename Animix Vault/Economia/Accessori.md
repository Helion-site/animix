---
tags: [animix, economia, estetica]
---

# Accessori

> [!info] Prima versione
> 41 accessori proposti da Claude: 29 per allenatori e animali, più 12 arene. **Nessuno dà vantaggi di gioco**: servono solo a farsi riconoscere. Prezzi da testare.

## Come si vedono in 2.5D

La telecamera guarda dall'alto e gli sprite sono piccoli (vedi [[Stack Kotlin e grafica 2.5D]]). Si vedono bene la testa, la schiena e il terreno attorno. I dettagli piccoli, come anelli, orecchini e scritte, invece spariscono. Per questo ogni accessorio segue almeno una di queste regole:

- **Cambia la sagoma:** cappelli alti, ali, zaini grandi.
- **Colori pieni** che staccano dal grigio della strada e dal verde dell'erba.
- **Si muove o brilla:** sciarpe e mantelli che svolazzano, luci che si vedono di notte.
- **Lascia qualcosa a terra:** scie e impronte, che dall'alto si vedono benissimo.

Ogni accessorio va disegnato nelle **4 direzioni** dello sprite (su, giù, destra e sinistra) e con le stesse animazioni di camminata.

## Posti

- L'allenatore ha **4 posti**: testa, schiena, corpo e scia. Si può indossare un accessorio per posto.
- Ogni **animale** ha **1 posto**.
- C'è anche un posto per l'**arena**, cioè il terreno delle tue lotte.

## Allenatore

### Testa

| # | Accessorio | Prezzo | Perché si vede |
|---|---|---|---|
| 1 | Cappello da alpino con la piuma | 150 | La piuma lunga spunta sopra la sagoma |
| 2 | Berretto con pompon gigante | 60 | Il pompon è grande quanto la testa e rimbalza quando cammini |
| 3 | Cappello da pescatore giallo | 60 | Tesa larga e giallo acceso: dall'alto è un cerchio |
| 4 | Casco da bici con luce | 80 | Di notte la luce lampeggia |
| 5 | Orecchie da volpe | 100 | Due punte arancioni che cambiano la sagoma |
| 6 | Corona di foglie | 120 | Verde brillante, le foglie si muovono col vento |
| 7 | Lampada frontale | 120 | Di notte proietta un cono di luce sulla strada davanti a te |

### Schiena

| # | Accessorio | Prezzo | Perché si vede |
|---|---|---|---|
| 8 | Zaino a forma di uovo | 100 | Grande e tondo, si vede da dietro e di lato |
| 9 | Guscio di tartaruga | 150 | Copre tutta la schiena, verde con il disegno a esagoni |
| 10 | Ali da farfalla | 300 | Grandi e colorate, battono piano quando sei fermo |
| 11 | Canna da pesca | 80 | Una linea lunga che sporge sopra la testa |
| 12 | Ombrello a pois | 70 | Dall'alto è un grande cerchio colorato che copre l'allenatore |
| 13 | Mantello con l'aquila del Friuli | premio | Blu con l'aquila gialla, svolazza quando cammini. **Non si compra:** è il premio per chi batte i 3 boss (vedi [[Npc]]) |

### Corpo

| # | Accessorio | Prezzo | Perché si vede |
|---|---|---|---|
| 14 | Sciarpa lunghissima | 60 | La coda di stoffa segue i passi |
| 15 | Gilet catarifrangente | 40 | Di notte le strisce brillano |
| 16 | Salvagente a paperella | 80 | Un anello giallo attorno alla vita: dall'alto si vede benissimo |
| 17 | Tuta da apicoltore | 200 | Cambia tutto il colore dell'allenatore, con la retina sul cappello |
| 18 | Poncho a righe | 90 | Righe larghe e colorate, si allarga quando corri |

### Scia

| # | Accessorio | Prezzo | Perché si vede |
|---|---|---|---|
| 19 | Impronte di zampe | 100 | Restano sulla strada per 2 secondi dopo il passaggio |
| 20 | Scia di foglie | 150 | Foglie che cadono dietro di te |
| 21 | Scia di bolle | 150 | Bolle che salgono e scoppiano |
| 22 | Lucciole | 250 | Di notte ti girano intorno dei puntini luminosi |
| 23 | Nuvoletta personale | 300 | Una piccola nuvola sopra la testa che fa piovere solo su di te. A Udine non poteva mancare |

## Animali

| # | Accessorio | Prezzo | Perché si vede |
|---|---|---|---|
| 24 | Bandana rossa | 40 | Un triangolo di colore sul collo, anche sugli animali piccoli |
| 25 | Collare con campanella grande | 50 | La campanella brilla e suona quando l'animale entra in lotta |
| 26 | Cappellino da festa | 60 | Un cono a righe sopra la testa |
| 27 | Occhiali da sole | 80 | Lenti scure che riflettono la luce |
| 28 | Mantellina da supereroe | 120 | Svolazza quando l'animale attacca |
| 29 | Fiocco gigante | 50 | Un fiocco grande quanto la testa |

## Arene

L'arena è il **posto dove si lotta**: il terreno sotto gli animali e lo sfondo dietro. Occupa tutto lo schermo, quindi è l'accessorio che si nota di più.

- Si usa nelle **tue lotte**.
- Quando qualcuno attacca una **tua palestra**, lotta nella tua arena: è il modo per far vedere a tutti chi la tiene.
- Le arene non danno vantaggi: i loro effetti sono solo da vedere.

### Normali

| # | Arena | Prezzo | Com'è fatta |
|---|---|---|---|
| 30 | Castello di Udine | 200 | Il prato del Castello con le mura dietro e la bandiera che sventola |
| 31 | Parco Moretti | 150 | Prato e panchine, gli alberi si muovono col vento e ogni tanto passa uno scoiattolo |
| 32 | Piscina di Pasian di Prato | 200 | Bordo vasca e trampolino. L'acqua riflette la luce e gli attacchi d'Acqua fanno schizzi veri |
| 33 | Binari della stazione | 250 | Si lotta tra i binari. Ogni tanto sullo sfondo passa un treno e fa tremare lo schermo |
| 34 | Parcheggio di Città Fiera | 200 | Righe gialle e carrelli. Di sera si accendono le insegne luminose |

### Speciali

Più grandi e più animate, con dettagli che cambiano durante la lotta.

| # | Arena | Prezzo | Com'è fatta | Dettagli |
|---|---|---|---|---|
| 35 | Piazza della Libertà di notte | 800 | La piazza con i lampioni, la loggia e la fontana | Tra le 20 e le 6, con l'ora vera del telefono, le luci si accendono una a una. A ogni colpo forte i piccioni si alzano in volo |
| 36 | Isonzo | 900 | Si lotta sui sassi bianchi in mezzo al fiume verde smeraldo | L'acqua scorre ai lati. La mattina c'è la nebbia, che si dirada durante la lotta |
| 37 | Carso in autunno | 1.000 | Rocce bianche e il sommaco rosso fuoco | Le foglie rosse cadono con la bora, che soffia più forte quando un animale usa una firma |

### Leggendarie

Le più care e le più dettagliate: piene di animazioni, cambiano con l'ora del giorno e **reagiscono a quello che succede in lotta**. Sono pensate per chi ha già tutto.

| # | Arena | Prezzo | Com'è fatta | Dettagli |
|---|---|---|---|---|
| 38 | Laguna di Grado al tramonto | 2.500 | Una passerella di legno sull'acqua, con i casoni dei pescatori sullo sfondo | Il cielo cambia colore con l'ora vera: arancione al tramonto, stellato di notte. L'acqua riflette tutto, gli animali compresi. I gabbiani passano bassi, e quando un animale va fuori combattimento si alza uno stormo |
| 39 | Vetta delle Alpi Giulie | 3.000 | Una cresta di neve sopra le nuvole | Il vento solleva la neve e le impronte degli animali restano nella neve. Quando un animale usa una firma di Montagna, sullo sfondo si stacca una valanga |
| 40 | Grotta Gigante | 4.000 | Una grotta enorme piena di stalattiti, al buio | La grotta è illuminata solo dagli attacchi: ogni colpo accende per un attimo le pareti. Le gocce cadono a tempo e ogni attacco fa l'eco. Con un QTE Perfetto si illumina tutta la grotta |
| 41 | Aurora sul Castello | 5.000 | Il Castello di Udine di notte, con un'aurora boreale che non si è mai vista in Friuli | L'aurora cambia colore in base al tipo dell'animale in campo. Ogni tanto passa una stella cadente, e quando vinci partono i fuochi d'artificio sopra il Castello. È l'arena più cara del gioco |

> [!tip] Proposta: arene leggendarie
> - Sono **molto care** apposta: 5.000 coin sono circa due mesi di risparmio per un giocatore con 3 palestre (vedi [[Economia dei coin]]). Chi ne ha una lo fanno vedere a tutti.
> - Sono anche le più lunghe da disegnare: conviene farne **una alla volta** e metterla in vendita quando è pronta, come un evento.

> [!tip] Proposta
> - Gli accessori sono una spesa che **toglie coin dal gioco** senza cambiare gli equilibri: perfetti per chi ha già tutto. Vedi [[Economia dei coin]].
> - Qualche accessorio come premio, come il mantello, dà un motivo in più per battere i boss o finire le missioni.

Vedi anche: [[Negozio e oggetti]], [[Stack Kotlin e grafica 2.5D]].
