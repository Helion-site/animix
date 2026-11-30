# Animix: il gioco

Versione 0.13: si gioca da soli e online con gli amici. Kotlin con libGDX. Le regole e i dati vengono dal vault Obsidian (`../Animix Vault`).

## Cosa c'è

| Cartella | Cosa contiene |
|---|---|
| `regole/` | Le regole in Kotlin puro: animali, attacchi, lotte, IA, oggetti, pull, uova, palestre, missioni, salvataggio. Con i test |
| `core/` | Il gioco libGDX: zone in 2.5D, NPC, finestre, lotte, i 12 QTE |
| `desktop/` | Avvio su PC, per provare il gioco mentre si sviluppa |
| `android/` | Avvio sul telefono |
| `../strumenti/zone_png.py` | Porta nel gioco le mappe PNG del vault: scrive `assets/zone/` (le caselle) e `assets/mappe/` (i PNG) |

### Il gioco

- **Inizio:** scegli chi sei tra i 7. Questo decide dove abiti e qual è la tua palestra di casa. Poi la vicina ti fa scegliere il primo animale.
- **Le mappe sono i PNG del vault:** il mondo è la stessa griglia di caselle dei PNG, alzata in 2.5D. Si cammina solo dentro le mappe e non sugli edifici, sui muri o nell'acqua. Le zone sono 12:
  - a Udine: le strade tra le zone, il centro, il Castello, Parco Moretti, la stazione, lo stadio, Pasian di Prato e Città Fiera;
  - a Gorizia: tutta Gorizia, la stazione, il centro e il castello, il parco e la casa.
- **Location:** in ogni mappa è aperta la parte attorno a palestre, negozi, case, allenatori e chest (circa 45 metri), i parchi interi che la toccano (per esempio tutto Parco Moretti) e le vie vicine che fanno un giro. Le vie si aprono a tratti interi, da incrocio a incrocio (con le linee delle strade di OpenStreetMap): o sono aperte da parte a parte, o si chiudono già all'incrocio. Niente vicoli ciechi: i tratti che finirebbero nel nulla si tolgono, quelli vicini si collegano se basta un pezzo corto (fino a 80 metri). Il resto è chiuso: più scuro, con una staccionata. Tra una location e l'altra si cammina sulle strade vere (i percorsi del PNG "Udine: le strade tra le zone"). Le parti aperte le calcola `strumenti/zone_aperte.py`: i percorsi passano anche sui ponti e ogni mappa è tutta collegata. Niente parchi aperti a metà: un parco o si apre tutto (un parchetto con i suoi vialetti) o si chiude. Poi ci sono i ritocchi a mano, zona per zona, in `strumenti/ritocchi_zone.py`: resta aperto solo quello che serve (i posti con le cose, i parchi veri, i percorsi tra le zone).
- **Vita nelle mappe:** panchine, cespugli e fiori nei parchi, lampioni (accesi di notte), cestini, fontane e fioriere nelle piazze, auto nei parcheggi, bici. Passanti che camminano per conto loro, qualcuno con il cane: avvicinati e tocca "!" per sentire cosa dicono.
- **Passare da una mappa all'altra:** le mappe sanno dove stanno davvero, quindi uscendo da un lato si entra nella mappa che c'è lì. Entrando nel riquadro di una mappa più dettagliata (per esempio il Castello dentro il centro) si passa a quella.
- **Trucchi (Menu → Trucchi):** teletrasporto in ogni zona o accanto a ogni cosa, soldi, qualsiasi animale al livello 5, 25 o 50, oggetti oltre il limite dello zaino, cura e +5 livelli alla squadra, livelli dell'allenatore, ora del giorno avanti (non si salva: alla riapertura torna l'ora vera), chest chiuse di nuovo e allenatori di nuovo sfidabili. Si salva come una partita normale, anche online. Dal PC: `--finestra=trucchi` o `--finestra=trucchi-animali`.
- **Acqua:** più chiara vicino alla riva e più blu in mezzo, con le increspature e la schiuma lungo le rive. L'acqua accanto alla parte aperta si vede colorata anche se non ci si cammina. Si controlla senza aprire il gioco con `animix.desktop.FoglioAcquaKt`.
- **Interni:** le 3 scuole (porte in Udine centro), la galleria di Città Fiera e le case dei giocatori. Fuori c'è una porta con la freccia gialla: si entra toccandola o con "!". Dentro la mappa diventa solo l'edificio; i piani delle scuole sono zone diverse, collegate dalle scale. Si esce dalla porta d'uscita o dal bordo, e si torna davanti alla porta. Dentro non ci sono animali selvatici, tranne nel verde. Le zone interne le prepara `strumenti/interni.py`.
- **Mappa (bottone o tasto M):** mostra il PNG della zona, o quello di tutta la città, con il punto dove sei. Si ingrandisce con due dita (su PC con la rotella), si sposta trascinando, doppio tocco per tornare normale. La spunta "Dove non puoi andare" mette le ombre sulle parti chiuse.
- **Movimento libero:**
  - joystick in basso a sinistra; su PC frecce o WASD; oppure tocca dove andare;
  - il bottone giallo "!" fa parlare con chi è vicino (su PC il tasto E o lo spazio).
- **Spostarsi lontano:**
  - in bus tra le fermate della stessa città;
  - in treno tra Udine e Gorizia, con biglietto o abbonamento.
- **Incontri:** nell'erba alta, tra le canne, nei vicoli e, più di rado, per strada. Di notte (20-6) escono gli animali notturni e il mondo si scurisce.
- **14 allenatori di strada:**
  - la prima vittoria dà 10 coin;
  - poi una rivincita al giorno, solo per l'esperienza;
  - Nane c'è solo di notte.
- **16 palestre:**
  - **le tue:** stipendio di 1 coin ogni 15 minuti per difensore, al massimo 50 al giorno. Fino a 3 difensori, che si stancano e mangiano;
  - **dei custodi e dei boss:** batti chi la tiene e diventa tua;
  - **degli amici:** si vedono, ma non si attaccano finché non c'è la parte online.
- **Negozi:**
  - Bepi e Mirela: cibo, cure, oggetti per gli incontri, potenziamenti;
  - Sandra: pull;
  - Catine: uova e lampada;
  - Ines: libro delle abilità;
  - il veterinario.
- **Persone:** Nonno Pieri (il raro del giorno), l'edicola (il giornale) e 31 chest.
- **Missioni:** 3 al giorno, da 28 possibili. Assalto e Muro arrivano con l'online.
- **Abilità:** ai livelli 10, 20, 30, 40 e 50 dell'allenatore.
- **Lotte:**
  - contro selvatici, allenatori e palestre;
  - zaino in lotta (brodo, kit, sciroppo) e fuga dai selvatici;
  - i **12 QTE** servono a **difendersi**: quando l'avversario sta per colpirti con un attacco che ha un QTE (si vede nella "prossima mossa"), giochi il minigioco prima del turno. Difesa perfetta: danno ×0,9; mancata: ×1,1. Il ritmo dipende dalla Velocità di chi attacca. Quando colpisci tu, l'avversario si difende da solo.
- **Animali:** ritratti in pixel art 48×48 disegnati dal codice (`core/.../Ritratti.kt`), con forma, colori e dettagli di ogni specie. Per vederli tutti in un foglio senza aprire il gioco:

```powershell
& "$env:JAVA_HOME\bin\java" -cp "desktop\build\install\desktop\lib\*" animix.desktop.FoglioAnimaliKt animali.png
```

- **Lotte animate:** un passo alla volta: chi attacca scatta, il colpito trema e lampeggia, i danni salgono come numeri, la barra dei PV scende piano, chi va KO svanisce, chi entra arriva scorrendo. Toccando lo schermo le animazioni vanno più veloci.
- **Salvataggio:** sul telefono, da solo, ogni 20 secondi, dopo ogni azione e quando chiudi l'app.

### Scelte fatte da Claude, da confermare

- **Partita e animali:**
  - si parte con 50 coin, 3 crocchette e 2 brodi;
  - un doppione diventa subito esperienza per l'animale della stessa specie con il livello più alto;
  - gli animali catturati partono dal livello 1.
- **Incontri:**
  - probabilità a ogni passo: erba alta 3%, colle 2,5%, riva 2%, vie e piazze 0,3-0,4%;
  - dopo ogni lotta ci sono 25 passi senza animali;
  - il fischietto raddoppia le probabilità;
  - si cammina anche sul prato, non solo sulle strade.
- **Cure:**
  - il veterinario rianima un animale a terra con metà dei PV, oppure cura del tutto uno ferito: 50 coin in tutti e due i casi;
  - brodo e kit non rianimano;
  - quando tutta la squadra è a terra, si torna a casa con metà dei PV.
- **Nonno Pieri:** il raro del giorno appare 10 volte più spesso, ma solo dopo averci parlato.

## Provarlo su PC

Serve il JDK di Android Studio. In PowerShell, dalla cartella `gioco`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

```powershell
.\gradlew :desktop:run
```

Senza argomenti è la partita vera, salvata. Per provare una parte del gioco senza toccare il salvataggio:

```powershell
.\gradlew :desktop:run --args="--schermata=mondo --zona=centro --finestra=negozio"
```

Altri argomenti: `--schermata=lotta --contro=luca`, `--qte=Mirino`, `--nome=Roma`, `--ora=<millisecondi>` (per la notte).

## Creare l'APK per il telefono

```powershell
.\gradlew :android:assembleDebug
```

L'APK esce in `android/build/outputs/apk/debug/android-debug.apk`; una copia è in `Animix-0.13.apk`.

## Aggiornare i dati dal vault

Quando cambiano Schede animali, Attacchi o Elenco animali nel vault:

```powershell
python ..\strumenti\genera_schede.py
```

```powershell
python ..\strumenti\esporta_gioco.py
```

Quando cambiano le mappe PNG o i loro script (`mappa_udine.py`, `mappa_parchi.py`, `mappa_stazione.py`, `mappa_zone_udine.py`, `mappa_gorizia.py`, `interni.py`, `mappe_scuole.py`):

```powershell
python ..\strumenti\zone_png.py
```

Se cambiano i numeri delle Tabelle, vanno aggiornati a mano in `regole/src/main/kotlin/animix/regole/Regole.kt`. I prezzi sono in `Oggetti.kt`, gli NPC in `Personaggi.kt` e le missioni in `Missioni.kt`.

## Test

```powershell
.\gradlew :regole:test
```

## Parte online (Supabase)

È accesa: il progetto Supabase è nell'organizzazione "animix" (account executive), e `assets/online.properties` ha il suo URL e la chiave publishable. Il database è `supabase/animix.sql`, già applicato. Se `online.properties` resta vuoto, il gioco va offline.

- La prima volta che qualcuno entra con un nome, la password che scrive diventa quella di quel nome: ognuno deve entrare con il suo.
- Se qualcuno dimentica la password, nel SQL Editor di Supabase:

```sql
update giocatori set password = null where nome = 'Silvy';
```

  Poi alla prossima entrata sceglie una password nuova. Al posto di Silvy va il nome giusto.
- Su un progetto nuovo: SQL Editor, incolla `supabase/animix.sql`, Run, poi URL e chiave in `assets/online.properties` e rifai l'APK.

Cosa fa:
- **Accesso:**
  - si sceglie chi sei e si scrive la password; la prima volta la scegli tu;
  - il server controlla la password a ogni chiamata e il telefono se la ricorda;
  - l'app non può leggere né scrivere le tabelle, solo chiamare le funzioni.
- **Partita:** si salva sul telefono e sul server; vince la più recente, così si può cambiare telefono.
- **Palestre condivise:**
  - stipendio, stanchezza e cibo calcolati dal server;
  - si attaccano le palestre degli amici anche quando sono offline;
  - chi perde una palestra si riprende i difensori e perde i coin non ritirati.
- **Amici e notizie:**
  - gli amici online nella stessa zona si vedono camminare: toccandoli si propone uno scambio di animali e coin, o una sfida a turni simultanei con 20 secondi per scegliere;
  - il giornale mostra le notizie di tutti: palestre rubate, boss battuti, sfide.
- **Missioni:** online si aggiungono Assalto e Muro.

## Prossimi passi

- Provare la parte online con due telefoni: scambi e sfide insieme.
- Le notifiche sul telefono (Firebase Cloud Messaging): serve un progetto Firebase.
- La grafica vera al posto di quella provvisoria disegnata dal codice. Poi musica, suoni, accessori e arene.
