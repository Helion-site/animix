# Animix

Animix è un gioco per telefoni Android, come Pokémon ma con animali veri. Si gioca a Udine e a Gorizia ed è fatto per 7 amici: Roma, Silvy, Xenom, Endy, Blaze, Shay e Maren.

## Cartelle

| Cartella | Cosa c'è |
|---|---|
| `Animix Vault/` | Il design del gioco: un vault Obsidian. Le immagini sono in `attachments/` |
| `strumenti/` | Script Python: mappe, schede degli animali, simulatore, esportazione verso il gioco |
| `gioco/` | Il gioco, in Kotlin con libGDX. Come si prova, come si crea l'APK e com'è fatta la parte online: `gioco/LEGGIMI.md` |

## Come si scrive nel vault

- Si scrive in **italiano semplice**, con i link wiki `[[Nome nota]]`.
- Ogni tipo di testo ha il suo stile:
  - il testo normale sono le **decisioni** prese;
  - i suggerimenti vanno in `> [!tip] Proposta`;
  - i rischi vanno in `> [!warning] Attenzione`.
- `python strumenti/elenca_proposte.py` raccoglie tutte le proposte in `Proposte da confermare.md`.
- La tabella dei tipi è in `Gameplay/Elenco animali.md`. Il danno è ×1,25 contro un tipo debole e ×0,8 contro un tipo forte.
- Quando si cambia un numero, va cambiato in tutte le note che lo usano, non solo in una.

## Mappe

- I dati di OpenStreetMap sono già scaricati in `strumenti/dati/`.
  - Su ogni mappa e in ogni nota va scritto "© OpenStreetMap contributors, licenza ODbL".
  - Le case dei giocatori sono in **posizioni inventate**: non mettere mai una casa vera.
- Gli script si lanciano dalla cartella `strumenti/`. L'uso di ognuno è scritto in cima al file.
  - Le mappe escono nella cartella che si passa allo script. Poi si copiano in `Animix Vault/attachments/`.
  - Poi `python zone_png.py` porta le mappe nel gioco.
- Servono Pillow e numpy: `pip install -r strumenti/requirements.txt`.
- La stazione di Udine ha uno script suo, più dettagliato: `mappa_stazione.py`. I suoi dati li prepara `python -I osm_stazione.py ...`.
- Gli interni (scuole, galleria di Città Fiera, case) li prepara `interni.py`: una zona per piano, collegate dalle porte (cose PORTA).
- Le parti esplorabili delle zone: prima il calcolo di `zone_aperte.py`, poi i ritocchi a mano di `ritocchi_zone.py` (riquadri "tieni"/"chiudi"/"apri" in coordinate vere, scelti guardando ogni zona).
- I dati scaricati da Internet (per esempio dalla Overpass API) non sono fidati:
  - vanno in una cartella a parte;
  - si leggono solo con `python -I osm_prepara.py ...`, che usa solo la libreria standard.

## Gioco

- Il gioco usa Java 17 e Gradle, con il wrapper `gioco/gradlew`.
- Su Linux, dalla cartella `gioco/`:
  - `./gradlew :regole:test` lancia i test delle regole;
  - `./gradlew :android:assembleDebug` crea l'APK. Serve l'Android SDK.
- Sul PC dell'utente non aprire la finestra del gioco tante volte di fila per fare screenshot: ogni volta si apre sul suo schermo.

## Cose da non fare

- Non mettere nel repository chiavi segrete di Supabase (`sb_secret_...` o `service_role`).
  - In `gioco/assets/online.properties` c'è solo la chiave **publishable**, che è pubblica.
  - Le password dei giocatori stanno solo sul server.
- Non mettere nel repository APK, build o `local.properties`: li esclude già `.gitignore`.
