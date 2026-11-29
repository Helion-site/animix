---
tags: [animix, tabelle, bilanciamento]
---

# Prova correzioni

> [!info] Generato dal simulatore
> Scritto il 29/11/2026 con `python simula.py --prova` in 91 secondi. **Non modificare a mano.** Le correzioni sono solo nel simulatore: le note del vault non sono cambiate.

## Correzioni provate

**Le 2 correzioni:**

1. **Tipi ancora più leggeri:** Tipo forte ×1,25 e tipo debole ×0,8, invece di ×1,5 e ×0,75.
2. **Robusti meno robusti:** Ruolo Robusto: Vita 30%, Attacco 20%, Difesa 32%, Velocità 18% (invece di 33/18/34/15).

**Un'idea in più**, provata insieme alle correzioni:

3. **Rarità più vicine:** Somme delle statistiche 240, 258, 276, 297, 320 e 400, invece di 240, 270, 300, 330, 360 e 450. I mitici restano i più forti.

## Prima e dopo

✅ = obiettivo raggiunto, ⚠️ = non ancora. Gli obiettivi li ho scelti io in base alle note: si possono cambiare.

| Cosa | Obiettivo | Prima | Con le 2 correzioni | Con anche l'idea |
|---|---|---|---|---|
| 1 contro 1 della stessa rarità: vince chi ha il tipo forte | 65-80% | 87% ⚠️ | 78% ✅ | 78% ✅ |
| Animali Veloci contro la stessa rarità | 42-58% | 38% ⚠️ | 37% ⚠️ | 37% ⚠️ |
| Animali Robusti contro la stessa rarità | 42-58% | 62% ⚠️ | 61% ⚠️ | 61% ⚠️ |
| Animali Forti contro la stessa rarità | 42-58% | 54% ✅ | 56% ✅ | 57% ✅ |
| Animali Equilibrati contro la stessa rarità | 42-58% | 54% ✅ | 58% ✅ | 56% ✅ |
| Animali fuori misura nella loro rarità | al massimo 10 | 18 ⚠️ | 17 ⚠️ | 23 ⚠️ |
| 1 contro 1: un comune batte un raro | almeno 15% | 14% ⚠️ | 10% ⚠️ | 22% ✅ |
| 3 contro 3 tra rarità vicine: la più debole vince almeno | almeno 20% | 10% ⚠️ | 7% ⚠️ | 8% ⚠️ |
| Livello 10: il buon giocatore batte chi usa sempre l'attacco più forte | almeno 55% | 58% ✅ | 60% ✅ | 57% ✅ |
| Livello 25: il buon giocatore batte chi usa sempre l'attacco più forte | almeno 60% | 56% ⚠️ | 59% ⚠️ | 62% ✅ |
| Livello 50: il buon giocatore batte chi usa sempre l'attacco più forte | almeno 60% | 64% ✅ | 62% ✅ | 62% ✅ |
| Sempre Perfetto contro sempre Mancato | meno della riga sopra | 66% ⚠️ | 65% ⚠️ | 64% ⚠️ |
| Difensori dopo 8 ore senza mangiare: vince chi attacca | al massimo 75% | 72% ✅ | 77% ⚠️ | 80% ⚠️ |
| Difensori dopo 24 ore senza mangiare: vince chi attacca | al massimo 90% | 86% ✅ | 85% ✅ | 86% ✅ |
| Livello 5: lotte vinte contro i selvatici | almeno 50% | 83% ✅ | 80% ✅ | 84% ✅ |
| Giorni per il livello 50, con 10 lotte al giorno | da decidere | 77 | 80 | 75 |
| Giorni per il livello 50, unendo anche i doppioni | da decidere | 47 | 48 | 46 |
| Palestra con 2 difensori: il cibo costa | al massimo 50% delle entrate | 36% ✅ | 36% ✅ | 36% ✅ |
| Palestra con 3 difensori: il cibo costa | al massimo 50% delle entrate | 54% ⚠️ | 54% ⚠️ | 54% ⚠️ |
| Pull a settimana per tutto il gruppo | da decidere | 82 | 82 | 82 |

Obiettivi raggiunti: **8** su 17 prima, **8** con le 2 correzioni, **10** con anche l'idea.

## Problemi che restano con tutte le correzioni

- **23 animali** sono molto più forti o più deboli degli altri della stessa rarità (vedi Animali fuori misura).
- I ruoli non sono alla pari: **Robusto** 61%, **Veloce** 37% di vittorie contro animali della stessa rarità.
- Al livello 10 anche un buon giocatore batte chi usa sempre l'attacco più forte solo il **57%** delle volte: a quel livello la strategia conta poco.
- Al livello 10 le regole per NPC e difensori scritte nella nota Lotte perdono contro chi usa sempre l'attacco più forte (**30%**): NPC e difensori sarebbero troppo facili.
- Al livello 25 le regole per NPC e difensori scritte nella nota Lotte perdono contro chi usa sempre l'attacco più forte (**48%**): NPC e difensori sarebbero troppo facili.
- Tra squadre di rarità vicine la più debole a volte vince solo il **8%**: il salto di statistiche tra una rarità e l'altra pesa molto.
- I QTE pesano più della strategia: chi fa sempre Perfetto batte chi sbaglia sempre il **64%** delle volte, mentre un buon giocatore batte chi usa sempre l'attacco più forte il 62%.
- Dopo **8 ore** senza mangiare (una notte) un difensore perde il **80%** delle lotte contro una squadra uguale ma in forma. Con la stanchezza calano: Attacco, Velocità.
- L'IA non usa mai **1 attacchi**: Sonar. O sono deboli, o l'IA non sa quando usarli.
- Con **3 difensori** il cibo costa il 54% di quello che rende la palestra (netto 23 coin al giorno). La nota Palestre consiglia al massimo il 40-50%.

Il report completo, con i numeri di adesso, è in [[Bilanciamento]].
