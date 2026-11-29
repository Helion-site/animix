---
tags: [animix, tabelle, bilanciamento]
---

# Bilanciamento

> [!info] Generato dal simulatore
> Scritto il 29/11/2026 dal simulatore in `strumenti/simulatore`, che legge animali e attacchi da questo vault. **Non modificare a mano**: rilancia il simulatore e la nota si riscrive da sola.
> ```
> cd strumenti/simulatore
> python simula.py
> ```
> Più di 24.420 lotte simulate in 34 secondi. I numeri delle regole sono in `regole.py`, copiati da [[Prezzi]], [[Probabilità]] e [[Numeri di gioco]]. Prove di correzioni: [[Prova correzioni]].

## Cosa non torna

- **25 animali** sono molto più forti o più deboli degli altri della stessa rarità (vedi Animali fuori misura).
- I ruoli non sono alla pari: **Robusto** 64%, **Veloce** 36% di vittorie contro animali della stessa rarità.
- Al livello 10 anche un buon giocatore batte chi usa sempre l'attacco più forte solo il **56%** delle volte: a quel livello la strategia conta poco.
- Tra squadre di rarità vicine la più debole a volte vince solo il **9%**: il salto di statistiche tra una rarità e l'altra pesa molto.
- I QTE pesano più della strategia: chi fa sempre Perfetto batte chi sbaglia sempre il **65%** delle volte, mentre un buon giocatore batte chi usa sempre l'attacco più forte il 61%.
- Con **3 difensori** il cibo costa il 54% di quello che rende la palestra (netto 23 coin al giorno). La nota Palestre consiglia al massimo il 40-50%.

## Lotte

### Rarità contro rarità

Ogni animale contro ogni altro, 1 contro 1, tutti al livello 50. La riga dice quante volte vince la rarità della riga contro quella della colonna.

| Rarità | Comune | Non comune | Raro | Epico | Leggendario | Mitico |
|---|---|---|---|---|---|---|
| **Comune** | 50% | 26% | 22% | 13% | 6% | 1% |
| **Non comune** | 74% | 50% | 37% | 25% | 14% | 4% |
| **Raro** | 79% | 62% | 49% | 25% | 17% | 8% |
| **Epico** | 87% | 75% | 74% | 50% | 41% | 9% |
| **Leggendario** | 94% | 84% | 82% | 61% | 49% | 7% |
| **Mitico** | 99% | 96% | 92% | 91% | 94% | 50% |

Vittorie contro tutti gli altri animali, per rarità:

| Rarità | Media | Il più debole | Il più forte |
|---|---|---|---|
| Comune | 27% | 11% | 63% |
| Non comune | 45% | 29% | 70% |
| Raro | 52% | 36% | 76% |
| Epico | 66% | 32% | 82% |
| Leggendario | 73% | 56% | 84% |
| Mitico | 90% | 77% | 98% |

### Animali fuori misura

Animali che vincono almeno 15 punti in più o in meno della media della loro rarità.

| Animale | Rarità | Tipo | Ruolo | Vittorie | Media rarità |  |
|---|---|---|---|---|---|---|
| Ratto | Comune | Urbano | Veloce | 11% | 27% | più debole |
| Pettirosso | Comune | Volante | Veloce | 11% | 27% | più debole |
| Zanzara tigre | Comune | Insetto | Veloce | 12% | 27% | più debole |
| Nutria | Comune | Acqua | Robusto | 59% | 27% | più forte |
| Lumaca | Comune | Erba | Robusto | 48% | 27% | più forte |
| Piccione | Comune | Urbano | Equilibrato | 50% | 27% | più forte |
| Cornacchia grigia | Comune | Urbano | Equilibrato | 60% | 27% | più forte |
| Formica | Comune | Insetto | Robusto | 56% | 27% | più forte |
| Coccinella | Comune | Insetto | Robusto | 44% | 27% | più forte |
| Falena | Comune | Notturno | Equilibrato | 63% | 27% | più forte |
| Faina | Non comune | Notturno | Veloce | 29% | 45% | più debole |
| Ghiro | Non comune | Erba | Robusto | 62% | 45% | più forte |
| Cinghiale | Non comune | Erba | Forte | 65% | 45% | più forte |
| Airone cenerino | Non comune | Volante | Forte | 63% | 45% | più forte |
| Scorpione italiano | Non comune | Notturno | Robusto | 70% | 45% | più forte |
| Procione | Raro | Urbano | Equilibrato | 37% | 52% | più debole |
| Saettone | Raro | Montagna | Veloce | 37% | 52% | più debole |
| Gatto selvatico | Raro | Montagna | Veloce | 36% | 52% | più debole |
| Camoscio | Raro | Montagna | Veloce | 37% | 52% | più debole |
| Vipera comune | Raro | Erba | Forte | 68% | 52% | più forte |
| Armadillo | Raro | Erba | Robusto | 76% | 52% | più forte |
| Gallo cedrone | Raro | Montagna | Equilibrato | 73% | 52% | più forte |
| Macaco | Epico | Urbano | Veloce | 32% | 66% | più debole |
| Lupo | Epico | Montagna | Forte | 82% | 66% | più forte |
| Pantera nera | Leggendario | Notturno | Veloce | 56% | 73% | più debole |

I 10 più forti e i 10 più deboli in assoluto:

| Più forti | Vittorie | Più deboli | Vittorie |
|---|---|---|---|
| Drago di Komodo (mitico) | 98% | Ratto (comune) | 11% |
| Iena maculata (mitico) | 96% | Pettirosso (comune) | 11% |
| Tarantola Golia (mitico) | 94% | Zanzara tigre (comune) | 12% |
| Squalo bianco (mitico) | 93% | Biscia d'acqua (comune) | 13% |
| Calabrone gigante asiatico (mitico) | 93% | Geco (comune) | 14% |
| Aquila arpia (mitico) | 92% | Cavalletta (comune) | 15% |
| Orca (mitico) | 91% | Lucertola muraiola (comune) | 16% |
| Giaguaro (mitico) | 91% | Rana verde (comune) | 16% |
| Elefante africano (mitico) | 91% | Pipistrello nano (comune) | 16% |
| Gorilla (mitico) | 89% | Ape (comune) | 16% |

### Tipi e ruoli

Solo lotte tra animali della **stessa rarità**, al livello 50.

| Situazione | Vittorie |
|---|---|
| Tipi neutri | 49% |
| Con il tipo debole | 22% |
| Con il tipo forte | 79% |

| Tipo | Animali | Vittorie contro tutti |
|---|---|---|
| Acqua | 19 | 49% |
| Erba | 22 | 55% |
| Urbano | 11 | 44% |
| Volante | 12 | 46% |
| Insetto | 16 | 44% |
| Notturno | 16 | 47% |
| Montagna | 15 | 60% |

| Ruolo | Vittorie contro la stessa rarità |
|---|---|
| Equilibrato | 54% |
| Forte | 54% |
| Robusto | 64% |
| Veloce | 36% |

### Strategia contro attacco più forte

Due squadre **identiche** da 3. Una gioca d'astuzia, l'altra usa sempre l'attacco che fa più danno subito.

- **Buon giocatore:** l'IA del simulatore, che dà un valore a ogni scelta guardando un turno avanti (combo, firme, difesa, cambi, Fiato).
- **NPC:** le regole della nota [[Lotte]]: la mossa migliore dal livello 25 in su, più errori sotto.

| Livello | Vince il buon giocatore | Vincono gli NPC |
|---|---|---|
| Livello 10 | 56% | 42% |
| Livello 25 | 65% | 60% |
| Livello 50 | 61% | 63% |

### Squadre di rarità diverse

3 contro 3 al livello 50, animali scelti a caso, tutti e due buoni giocatori.

| Sfida | Vince la squadra più debole |
|---|---|
| 3 comune contro 3 non comune | 25% |
| 3 comune contro 3 raro | 20% |
| 3 non comune contro 3 raro | 34% |
| 3 raro contro 3 epico | 28% |
| 3 epico contro 3 leggendario | 40% |
| 3 leggendario contro 3 mitico | 9% |

Cosa serve a dei comuni per battere dei rari:

| Sfida | Vincono i comuni |
|---|---|
| 3 comuni al livello 50 contro 3 rari NPC al livello 20, che a volte sbagliano | 100% |
| 3 comuni al livello 50 contro 3 rari al livello 40 | 82% |
| 3 comuni al livello 50 contro 3 rari al livello 30 | 91% |

### Quanto pesano i QTE

| Sfida, squadre identiche al livello 50 | Vince la prima |
|---|---|
| Sempre Perfetto contro sempre Mancato | 65% |
| Giocatore medio contro difensori del livello 50 guidati dal gioco | 40% |

Il "giocatore medio" è un'ipotesi del simulatore: fa Perfetto dal 60% (QTE lenti) al 25% (velocissimi).

### Difensori stanchi

Squadre identiche al livello 50: chi attacca è in forma, i difensori non mangiano da qualche ora. L'energia scende del 2,5% all'ora e con la stanchezza calano: Attacco, Velocità.

| Ore senza mangiare | Energia | Statistiche che calano | Vince chi attacca |
|---|---|---|---|
| 0 | 100% | 100% | 46% |
| 4 | 90% | 93% | 72% |
| 8 | 80% | 86% | 74% |
| 12 | 70% | 79% | 82% |
| 24 | 40% | 58% | 87% |

Attenzione: tra squadre identiche anche un piccolo svantaggio fa perdere quasi sempre. Per confronto, vedi Livelli e salti qui sotto.

### Livelli e salti

Squadre identiche: quanto conta un livello in più, soprattutto quando c'è un salto (10, 25, 50).

| Sfida | Vince il livello più basso |
|---|---|
| Livello 9 contro livello 10 | 3% |
| Livello 24 contro livello 25 | 12% |
| Livello 49 contro livello 50 | 17% |
| Livello 40 contro livello 50 | 11% |

### Attacchi usati dall'IA

Quante volte il buon giocatore ha usato ogni attacco in 1.500 lotte 3 contro 3 tra squadre a caso, al livello 50.

| Più usati | Usi | Quota |
|---|---|---|
| Chiudersi nel guscio | 16.925 | 20% |
| Morso | 5.414 | 6% |
| Ruminare | 5.058 | 6% |
| Agguato | 4.630 | 5% |
| Beccata | 4.604 | 5% |
| Pizzico | 3.250 | 4% |
| Balzo | 2.725 | 3% |
| Onda | 2.491 | 3% |
| Schizzo | 2.481 | 3% |
| Graffio | 2.385 | 3% |

**Quasi mai usati:** Abbraccio dell'orso, Artigli dal cielo, Artigli dell'arpia, Balzo della tigre, Barrito, Carica corazzata, Corrente, Fiuto del sangue, Furia del gorilla, Lingua appiccicosa, Mezzanotte, Morso del giaguaro, Occhi di lince, Ombra delle Ande, Ombra nera, Onda dell'orca, Piena, Pungiglione gigante, Ragnatela, Ribaltone, Risata della iena, Rovi, Salto dal tetto, Sonar, Stretta, Tempesta artica, Vento d'ali.

## Esperienza

Lotte contro selvatici: la mia squadra di 3 comuni e non comuni, tutti allo stesso livello, contro un selvatico scelto con le probabilità degli incontri. QTE: giocatore medio contro gioco.

| Livello della squadra | Vittorie | contro comuni | contro non comuni | contro rari | Esperienza a lotta per animale | Lotte per salire di livello |
|---|---|---|---|---|---|---|
| 5 | 83% | 94% | 70% | 0% | 2,7 | 18 |
| 10 | 90% | 98% | 85% | 15% | 6,4 | 16 |
| 15 | 92% | 99% | 84% | 46% | 10,4 | 14 |
| 20 | 91% | 97% | 89% | 27% | 14,2 | 14 |
| 25 | 92% | 97% | 88% | 69% | 17,8 | 14 |
| 30 | 91% | 95% | 86% | 75% | 22,6 | 13 |
| 35 | 87% | 92% | 78% | 83% | 23,7 | 15 |
| 40 | 84% | 92% | 77% | 53% | 27,4 | 15 |
| 45 | 83% | 89% | 77% | 52% | 29,5 | 15 |

Giorni per portare un animale dal livello 5 (il primo animale) a 10, 25 e 50:

| Ritmo | Livello 10 | Livello 25 | Livello 50 |
|---|---|---|---|
| 10 lotte al giorno | 13 | 39 | 78 |
| 10 lotte al giorno, con i doppioni | 4 | 18 | 47 |
| 25 lotte al giorno | 6 | 17 | 32 |
| 25 lotte al giorno, con i doppioni | 2 | 8 | 20 |

"Con i doppioni" vuol dire che unisce anche i doppioni della **stessa specie** che cattura. Ipotesi: si caccia in una zona con circa un quarto delle specie di ogni rarità.

## Economia

### Mantenere un difensore

L'energia scende del 5% all'ora, cioè del 120% al giorno. Quanto costa tenere un difensore sempre in forma:

| Come | Coin al giorno |
|---|---|
| Cibo del tipo giusto | 9 |
| Cibo di un altro tipo | 18 |
| Snack premium | 12 |
| Miele e cibo del tipo giusto | 20 |

Una palestra, con il cibo del tipo giusto:

| Difensori | Entrate | Cibo | Netto | Cibo / entrate | Ore per il tetto |
|---|---|---|---|---|---|
| 1 | 50 | 9 | 41 | 18% | 12,5 |
| 2 | 50 | 18 | 32 | 36% | 6,2 |
| 3 | 50 | 27 | 23 | 54% | 4,2 |

### Giocatori tipo

Al giorno, con il cibo del tipo giusto per tutti i difensori. Entrate: palestre e missioni. Uscite: cibo, cure e trasporti.

| Giocatore | Palestre | Difensori a palestra | Entrate | Uscite | Netto | Pull a settimana | Giorni per: Uovo | Giorni per: Libro delle abilità | Giorni per: Voliera | Giorni per: Arena leggendaria (5.000) |
|---|---|---|---|---|---|---|---|---|---|---|
| Tranquillo | 1 | 1 | 70 | 21 | 49 | 6,9 | 6 | 10 | 4 | 102 |
| Medio | 2 | 2 | 130 | 54 | 76 | 10,6 | 4 | 7 | 3 | 66 |
| Attivo | 4 | 2 | 230 | 101 | 129 | 18,1 | 2 | 4 | 2 | 39 |

### Tutto il gruppo

Con 2 tranquillo, 3 medio, 2 attivo: 16 palestre occupate.

| Cosa | Valore |
|---|---|
| Coin che entrano al giorno | 990 |
| Coin che restano al giorno, tolte le spese | 584 |
| Pull a settimana se si spende tutto nei pull | 82 |
| Non comune dai pull a settimana | 16,35 |
| Raro dai pull a settimana | 2,45 |
| Epico dai pull a settimana | 0,57 |
| Leggendario dai pull a settimana | 0,20 |
| Mitico dai pull a settimana | 0,04 |

### Quanto ci vuole a trovare una rarità sulla mappa

| Rarità | Incontri per il 50% | Giorni con 10 incontri al giorno | Giorni con 25 incontri al giorno |
|---|---|---|---|
| Raro | 17 | 2 | 1 |
| Epico | 99 | 10 | 4 |
| Leggendario | 277 | 28 | 11 |
| Mitico | 1.386 | 139 | 55 |

### Quanto costa trovare una rarità con i pull

| Rarità | Pull per il 50% | Coin | Pull per il 90% | Coin | Giorni di un giocatore medio (50%) |
|---|---|---|---|---|---|
| Raro | 23 | 1.150 | 76 | 3.800 | 15 |
| Epico | 99 | 4.950 | 328 | 16.400 | 65 |
| Leggendario | 277 | 13.850 | 920 | 46.000 | 182 |
| Mitico | 1.386 | 69.300 | 4.605 | 230.250 | 912 |

Vedi anche: [[Lotte]], [[Schede animali]], [[Attacchi]], [[Economia dei coin]].
