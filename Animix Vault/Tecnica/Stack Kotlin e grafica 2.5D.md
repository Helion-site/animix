---
tags: [animix, tecnica]
---

# Stack Kotlin e grafica 2.5D

## Decisioni prese

- Piattaforma: **telefono Android**.
- Linguaggio: **Kotlin**, il linguaggio di Android.
- Motore: **libGDX + KTX**.
- Database: **Supabase**.
- Cartina: dati **OpenStreetMap**, non Google Maps.
- Grafica: **2.5D** con profondità come nei Pokémon, **texture pixelate**.

> [!tip] Proposta: comandi touch
> Le strade sono gli unici posti dove si cammina, quindi basta **toccare un punto della strada** e l'allenatore ci arriva da solo. È più comodo di un joystick sullo schermo.

## Motore

**libGDX** è il motore più collaudato per Kotlin, e **KTX** aggiunge estensioni scritte apposta per Kotlin. Gira su PC e Android e gestisce il 3D con telecamera prospettica, cioè quello che serve per il 2.5D.

## Come ottenere il look 2.5D pixelato

- **Mondo a tile 3D semplici** (cubi e piani) con texture piccole, 16×16 o 32×32.
- **Allenatori e animali come sprite 2D** sempre girati verso la telecamera.
- **Telecamera fissa inclinata** di 45-60°, che segue il giocatore.
- **Filtro `Nearest`** sulle texture, così i pixel restano netti.
- Rendering a **bassa risoluzione** e poi ingrandimento per un numero intero (×3, ×4), così i pixel hanno tutti la stessa misura.

Il [[Layout prototipo Minecraft]] serve solo da guida per sapere dove sono i posti e come sono collegati. Il mondo del gioco si disegna liberamente, non blocco per blocco.

## Server

Palestre condivise, furti mentre sei offline e stipendio a tempo vogliono dire che **i dati non possono stare solo sul telefono di ognuno**. Per questo c'è un database su **Supabase**: account, coin, palestre, animali e NPC stanno lì.

- **Accesso:** una tabella con nome e password di ogni giocatore, salvate così come sono. Il telefono si ricorda la password. **Il controllo si fa sul server**, in una funzione del database: l'app non può leggere la tabella delle password. Vedi [[Giocatori]].

> [!warning] Attenzione: l'app non deve poter scrivere i coin
> Con Supabase l'app parla direttamente con il database. Se l'app può scrivere nella tabella dei coin, chiunque può darsi 10.000 coin. Quindi:
> - attivare la **Row Level Security** su tutte le tabelle, così l'app non può cambiare i dati direttamente e non può leggere le password;
> - ogni azione che tocca coin o palestre (ritirare, attaccare, comprare, conquistare) passa da una **funzione nel database**, che controlla prima nome e password, poi le regole, e solo dopo aggiorna i dati.

> [!tip] Proposta: calcoli a tempo
> - Il database non aggiunge coin ogni 15 minuti: salva **quando** il difensore è stato piazzato e la funzione di ritiro calcola tutto al momento:
>   `coin = min(tetto rimasto, minuti passati / 15)`.
>   Lo stesso vale per la stanchezza. È più semplice e non serve niente che giri in continuazione.
> - Dall'app Kotlin si usa la libreria **supabase-kt**.

> [!warning] Attenzione: le lotte
> Se una lotta la calcola il telefono, un giocatore potrebbe mandare "ho vinto" senza aver vinto. Tra 7 amici si può accettare all'inizio, ma la conquista di una palestra deve comunque passare da una funzione nel database.

## Struttura del progetto

Il gioco è nella cartella `gioco/`, accanto al vault. Come provarlo è in `gioco/LEGGIMI.md`.

| Cartella | Cosa contiene |
|---|---|
| `gioco/regole/` | Le regole in Kotlin puro: animali, attacchi, lotte, IA, oggetti, pull, uova, palestre, missioni, salvataggio. I dati vengono da questo vault |
| `gioco/core/` | Il gioco libGDX: le 5 zone in 2.5D, NPC, negozi, palestre, finestre, lotte e i 12 QTE |
| `gioco/desktop/` | Avvio su PC, per provarlo mentre si sviluppa |
| `gioco/android/` | Avvio sul telefono |
| `strumenti/` | Script: schede, simulatore, esportazione dei dati verso il gioco, mappe PNG portate nel gioco (`zone_png.py`) |

### Le mappe del gioco sono i PNG

Il mondo del gioco è la stessa griglia di caselle delle mappe PNG del vault: Udine centro, il Castello, i parchi, Pasian, Città Fiera, le strade tra le zone e le mappe di Gorizia.
- `strumenti/zone_png.py` rilancia gli script dei PNG, ne prende la griglia, i personaggi, le chest, le case e le zone notturne, e scrive `gioco/assets/zone/`.
- Si cammina solo dentro le mappe, e non su edifici, muri e acqua. Gli edifici diventano blocchi in 2.5D.
- Ogni mappa sa dove sta davvero (latitudine e longitudine). Uscendo da un lato si entra nella mappa che c'è lì; entrando nel riquadro di una mappa più dettagliata si passa a quella.
- Nel gioco la mappa (tasto M) è proprio il PNG, con il punto del giocatore.
- Le piante delle scuole non sono ancora a caselle: per ora le palestre delle scuole stanno davanti alla scuola, sulla mappa delle strade.

Strumenti usati: Kotlin 2.4, libGDX 1.14.2, Gradle 9.6, il JDK di Android Studio.

### Parte online

Il progetto Supabase è nell'organizzazione "animix" (account executive), a Francoforte, nel piano gratuito. Il database è in `gioco/supabase/animix.sql`, già applicato: 6 tabelle con la Row Level Security attiva e nessuna policy, più le funzioni che controllano nome e password. Il gioco le chiama con semplici richieste HTTP; Realtime non serve, perché ogni 5 secondi chiede lo stato del mondo. Le istruzioni sono in `gioco/LEGGIMI.md`.

> [!warning] Attenzione: cosa sta sul server e cosa no
> - **Sul server:** palestre, stipendio, stanchezza, furti, scambi e sfide. Le palestre sono di tutti, quindi le decide il server.
> - **Sul telefono:** coin e animali di ognuno. Il server ne tiene una copia, ma non controlla i conti, quindi chi vuole barare può farlo. Tra 7 amici va bene, come deciso per la sicurezza.
> - **Lotte:** contro le palestre e nelle sfide le calcola il telefono. Nelle sfide i due telefoni usano lo stesso seme, quindi vedono lo stesso risultato.

## Cartina

Una piccola cartina in un angolo dello schermo; se la tocchi si apre grande. Vedi [[Mappa e location]].

- Base della cartina: dati **OpenStreetMap**. Vedi [[Mappa e location]].

La posizione dell'allenatore è **solo nel gioco**: il gioco non usa il GPS del telefono.

> [!tip] Proposta
> La cartina di ogni zona è un'immagine disegnata. Il **punto del giocatore** si mette sulla cartina con una semplice proporzione tra le coordinate del mondo di gioco e quelle dell'immagine.

## Scambi, sfide e notifiche

- **Scambi:** una sola funzione nel database fa tutto lo scambio, o niente. Vedi [[Scambi e sfide]].
- **Sfide tra giocatori:** i turni passano in tempo reale con **Supabase Realtime**, ma chi vince lo decide sempre una funzione nel database.
- **Notifiche:** sul telefono arrivano con **Firebase Cloud Messaging**, che è gratuito. Le manda il server quando succede qualcosa, per esempio quando una palestra cambia proprietario. Vedi [[Notifiche]].

Vedi anche: [[Domande aperte]].
