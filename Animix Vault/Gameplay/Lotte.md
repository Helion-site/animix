---
tags: [animix, gameplay, lotte]
---

# Lotte

> [!info] Prima versione
> Sistema di lotta proposto da Claude. Tutti i numeri sono **da testare**. Gli attacchi sono in [[Attacchi]], statistiche e attacchi di ogni animale in [[Schede animali]].

## L'idea

La lotta deve essere **di strategia**: vince chi prepara bene i colpi, legge l'avversario e combina gli animali della squadra, non chi usa sempre l'attacco più forte. Per questo ci sono 4 meccaniche che lavorano insieme:

1. **Fiato:** gli attacchi forti costano, quindi non si possono usare a ogni turno.
2. **Segni e combo:** un attacco prepara, un altro sfrutta. Spesso li fanno due animali diversi.
3. **Intenzioni visibili:** vedi cosa sta per fare l'avversario e rispondi.
4. **Cambio:** con 3 animali scegli chi mettere in campo contro chi.

## Squadra e turni

- Si lotta con **3 animali**, scelti tra i 5 che porti con te (vedi [[Animali e catture]]). In palestra i difensori sono al massimo 3. In campo ce n'è uno alla volta.
- Vince chi mette fuori combattimento tutti gli animali dell'altro.
- A ogni turno scegli **un'azione**: un attacco dell'animale in campo, un **cambio** oppure un **oggetto** (per esempio una cura).
- Contro un selvatico, **se vinci lo catturi**: entra nella tua squadra, o va a casa se porti già 5 animali.
- **Prima** avvengono cambi, oggetti e mosse di 🟡 Supporto, **poi** gli attacchi. Tra gli attacchi agisce prima chi ha più **Velocità**. Alcuni attacchi agiscono sempre per primi.
- A **fine turno** si applicano veleno e cure a turni, e i segni scalano di un turno.
- **Dopo una vittoria** gli animali che sono scesi in campo prendono esperienza. Vedi [[Animali e catture]].
- Le **sfide tra giocatori** funzionano un po' diversamente, perché non si vedono le intenzioni. Vedi [[Scambi e sfide]].

## Fiato

- Il Fiato è **condiviso da tutta la squadra**: lo accumuli con un animale e lo spendi con un altro.
- Si parte con **2**. All'inizio di ogni turno **+1**. Massimo **6**.
- Ogni attacco ha un costo:

| Ruolo | Fiato | Esempio |
|---|---|---|
| 🟢 Base | 0 | Morso: debole, ma si può usare sempre |
| 🔵 Prepara | 1 | Spruzzo: rende l'avversario Bagnato |
| 🟡 Supporto | 0-2 | Pelle dura: dimezza il prossimo colpo |
| 🔴 Colpo | 1-3 | Frana: fa danno ×2,5 se l'avversario è Bagnato |
| ⭐ Firma | 4-5 | Valanga: il colpo più forte, ma costa quasi tutto il Fiato |

Una firma costa 5, quindi si usa al massimo ogni 4-5 turni. Nel frattempo conviene preparare. Dal livello 50 le firme costano 1 Fiato in meno (vedi [[Animali e catture]]).

## Segni

I segni sono effetti che restano per qualche turno. Dal livello 25 i segni messi da un animale durano 1 turno in più. Quelli **negativi** si tolgono anche con sciroppo o pomata (vedi [[Negozio e oggetti]]).

### Negativi (sull'avversario)

| Segno              | Effetto                                                                                    | Chi lo mette                                                                     | Chi lo sfrutta (Combo)                                        |
| ------------------ | ------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------- | ------------------------------------------------------------- |
| 💧 **Bagnato**     | −25% Velocità, per 4 turni                                                                 | Acqua (Spruzzo)                                                                  | Erba (Germoglio), Montagna (Frana): fango                     |
| 🕸️ **Impigliato** | Non può cambiare e non può nascondersi                                                     | Erba (Rovi), Insetto (Ragnatela), Acqua (Lingua appiccicosa), Montagna (Stretta) | Volante (Picchiata), Notturno (Artigli nel buio): preda ferma |
| 😨 **Spaventato**  | −25% Attacco, per 2 turni                                                                  | Urbano (Minaccia), Notturno (Verso nel buio)                                     | Urbano (Assalto del branco), Montagna (Carica in salita)      |
| 💫 **Stordito**    | Agisce per ultimo e **annulla un attacco in preparazione**, per 1 turno                    | Montagna (Cornata)                                                               | Acqua (Onda), Insetto (Sciame)                                |
| 🌫️ **Accecato**   | 30% di probabilità di sbagliare l'attacco, per 2 turni                                     | Volante (Polvere d'ali)                                                          | Urbano (Colpo basso), Notturno (Agguato)                      |
| ☠️ **Avvelenato**  | A fine turno perde il 4% dei PV per ogni dose (massimo 3 dosi), fino alla fine della lotta | Insetto (Pungiglione)                                                            | Insetto (Veleno in circolo): più dosi, più danno              |

### Positivi (su di sé)

| Segno | Effetto |
|---|---|
| 🛡️ **Guscio** | Il prossimo colpo subito fa metà danno |
| ⚡ **Carico** | Il prossimo attacco fa +50% |
| 👻 **Nascosto** | Il prossimo attacco nemico ha il 50% di probabilità di mancare |

### Combo

Un attacco con **Combo** fa **danno ×2,5** se il bersaglio ha il segno giusto, e il segno sparisce.

Ogni tipo **mette** un segno e ne **sfrutta** un altro, quindi le combo migliori nascono mettendo insieme tipi diversi. Per esempio:
- **Acqua → Montagna:** Spruzzo rende Bagnato, Frana fa ×2,5.
- **Montagna → Insetto:** Cornata stordisce, Sciame fa ×2,5.
- **Volante → Notturno:** Polvere d'ali acceca, Agguato fa ×2,5.

## Intenzioni visibili

Gli avversari sono sempre guidati dal gioco: selvatici, NPC e difensori delle [[Palestre]]. All'inizio di ogni turno mostrano un'**icona** con quello che faranno:

| Icona | Cosa farà |
|---|---|
| 🗡️ | Attacco debole |
| ⚔️ | Attacco forte (con il nome) |
| ✨ | Prepara un segno |
| 🛡️ | Si difende |
| 🔄 | Cambia animale |
| ⏳ | Sta preparando una firma: colpirà il turno dopo |

Così la lotta diventa un gioco di risposte:
- Vedi ⚔️ → usi Guscio, ti nascondi o cambi animale.
- Vedi ⏳ Valanga → lo stordisci con Cornata e la annulli.
- Vedi 🔄 → è il momento di preparare un segno, perché il colpo non arriva.

## Cambio

- Cambiare animale **usa il turno**, ma chi entra ha **Guscio**: conviene cambiare proprio quando arriva un colpo forte.
- Con **Richiamo** chi entra è anche **Carico**.
- **Corrente** costringe l'avversario a cambiare, e chi esce perde i segni positivi.
- Un animale **Impigliato** non può cambiare.

## Esempio

Squadra: **Trota** (Acqua) e **Capriolo** (Erba). Avversario: **Lontra** (Acqua). Tutti al livello 50.

| Turno | Fiato | Cosa succede |
|---|---|---|
| Inizio | 2 | |
| 1 | 3 → 2 | La Trota usa **Spruzzo**: la Lontra è Bagnata |
| 2 | 3 | La Lontra mostra ⚔️ **Piena**. Cambi: entra il Capriolo con Guscio, e la Piena gli fa metà danno |
| 3 | 4 → 2 | Il Capriolo usa **Germoglio**: ×1,25 perché Erba batte Acqua, ×2,5 per la combo con Bagnato. **Danno ×3,1** |

## Numeri

> [!tip] Proposta: formula
> - **Statistica al livello L** = valore base × (10 + L) ÷ 60 × salto. Il salto vale ×1 prima del livello 10, ×1,05 dal 10, ×1,10 dal 25 e ×1,15 al 50 (vedi [[Animali e catture]]). Senza i salti, al livello 50 vale il valore base, al livello 1 circa il 18% e al livello 25 circa il 58%. I valori base sono in [[Schede animali]].
> - **PV** = Vita × 2.
> - **Danno** = Potenza × potenziamento × Attacco ÷ Difesa × tipo × combo × Carico × Guscio × difesa (QTE di chi viene colpito). Il potenziamento è ×1 fino al livello 9, poi ×1,1, ×1,2 e ×1,3 ai salti.
>   - Tipo: ×1,25 se è forte contro il bersaglio, ×0,8 se è debole, ×1 negli altri casi. I tipi sono in cerchio (vedi [[Elenco animali]]).
>   - Combo ×2,5, Carico ×1,5, Guscio ×0,5.
>
> Con un animale equilibrato al livello 50 (Vita 60, quindi 120 PV), un attacco base fa circa 20 danni: servono 6 colpi. Un colpo con combo fa circa 90 danni: ne bastano 2.

## Come ragionano gli avversari

Selvatici, allenatori di strada, custodi, boss e difensori delle palestre sono guidati dal gioco. A ogni turno danno un **valore** a ogni azione possibile, guardando un turno avanti, e scelgono quella che vale di più:

- **Danno atteso:** contano il tipo, le combo, Carico, e il Guscio o il Nascosto dell'avversario.
- **Segni:** valgono di più se qualcuno della squadra può sfruttarli con una combo il turno dopo. Lo Stordito vale molto se l'avversario sta preparando una firma (⏳). Spaventato e Accecato valgono il danno che fanno evitare, il veleno il danno dei prossimi turni.
- **Difesa:** Guscio e Nascosto valgono di più quando l'avversario può fare un colpo forte, cioè ha tanto Fiato o sta preparando una firma.
- **Cure e Fiato:** una cura vale i PV che recupera davvero. Fiato guadagnato o rubato vale quanto il danno che permette di fare dopo.
- **Costo:** spendere Fiato ha un prezzo, ma più basso quando il Fiato è quasi al massimo e andrebbe sprecato.
- **Colpo finale:** se può mettere fuori combattimento l'avversario subito, lo fa con l'attacco che costa meno.
- **Cambio:** cambia animale se l'avversario ha il tipo forte contro di lui e in panchina ce n'è uno messo meglio.

### Quanto giocano bene

| Livello dell'animale in campo | Sceglie la mossa migliore |
|---|---|
| 1 | 40% delle volte |
| 5 | 50% |
| 10 | 62,5% |
| 15 | 75% |
| 20 | 87,5% |
| **25 e oltre** | **Sempre** |

- Dal **livello 25** in su l'avversario gioca **sempre la mossa migliore**.
- Sotto il 25 sbaglia più spesso: la probabilità di scegliere la mossa migliore è 40% al livello 1 e sale del 2,5% per livello. Quando sbaglia, usa un'azione a caso tra quelle che può pagare.
- È la stessa idea della difesa degli avversari con i QTE (vedi [[Quick time event]]): più è alto il livello, meno sbaglia.

Così all'inizio gli avversari sono più facili e lasciano spazio a chi impara, mentre dal livello 25 in su bisogna giocare bene per batterli. Come gioca questa IA si vede nel simulatore: vedi [[Bilanciamento]].

## Quick time event

Solo **alcuni attacchi** fanno partire un quick time event (QTE): un piccolo gioco di riflessi che fa **chi viene colpito**, per difendersi. Sono 45 attacchi su 79, soprattutto colpi forti e firme.

- Ci sono **12 tipi** di QTE, ognuno con un gesto diverso: mirino, cerchio, raffica, carica, freccia, sequenza, traccia, ritmo, equilibrio, morsa, scava e punto debole.
- Il ritmo dipende dalla **Velocità di chi attacca**: più è veloce, più è difficile difendersi.
- Difesa **Perfetta**: danno ×0,9. **Buona**: ×1. **Mancata**: ×1,1.
- Quando colpisci un avversario guidato dal gioco, si difende da solo: Perfetta il 25% delle volte al livello 1 e il 98% al livello 50.

Tutto il dettaglio è in [[Quick time event]].

Vedi anche: [[Attacchi]], [[Schede animali]], [[Elenco animali]], [[Palestre]], [[Domande aperte]].
