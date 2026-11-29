---
tags: [animix, design]
---

# Giocatori

Il gioco è pensato per **7 giocatori**:

| Giocatore | Tipo preferito | Location di casa | Note |
|---|---|---|---|
| Silvy | | Udine | La casa più in basso, a sud-est della stazione |
| Roma | | Pasian di Prato | |
| Blaze | | Gorizia | Vive con Maren e Shay |
| Maren | | Gorizia | Vive con Blaze e Shay |
| Shay | | Gorizia | Vive con Blaze e Maren |
| Xenom | | Udine | Sotto il parco grande, a ovest della stazione |
| Endy | | Udine | Sopra il parco grande, a ovest della stazione |

## Casa

- Ogni giocatore ha una **casa** sulla mappa e **parte da lì**.
- Ogni giocatore ha una **palestra vicino a casa**. La casa di Blaze, Maren e Shay ha quindi 3 palestre.

## Account

- Ogni giocatore ha una **password personale**, decisa da te e detta **di persona**. L'account si attiva solo con quella.
- La password è salvata così com'è **nel database** e **nel telefono**, così non va scritta ogni volta.
- Una sicurezza alta non serve: è un gioco tra 7 amici.
- **Il controllo della password si fa sempre sul server**, mai nel telefono. L'app non legge la tabella delle password: manda nome e password a una **funzione nel database**, che risponde sì o no. Così nessuno vede le password degli altri.

> [!tip] Proposta
> - La stessa verifica vale per ogni azione che tocca i coin: l'app manda nome e password, la funzione li controlla e solo dopo fa l'azione.
> - Le password le scegli tu, quindi non sono quelle che i giocatori usano altrove: se qualcuno le vede, il danno resta dentro Animix.
>
> Vedi [[Stack Kotlin e grafica 2.5D]].

Dove sono le case è nel [[Layout prototipo Minecraft]].

## Cosa cambia con 7 giocatori

- Ognuno parte con la **palestra di casa**, che non si perde mai. Tutte le altre palestre partono **neutrali** e vanno conquistate, poi i giocatori se le rubano a vicenda. Vedi [[Palestre]].

> [!tip] Proposta: specializzazioni
> Con le abilità scelte ogni 10 livelli (vedi [[Allenatori e abilità]]) è facile che ognuno diventi "quello dell'acqua" o "quello dell'erba". Con 7 amici è un bene: ognuno ha un ruolo riconoscibile e ci sono più motivi per scambiarsi animali o sfidarsi.

> [!tip] Proposta: bilanciamento a mano
> Con solo 7 giocatori i numeri sono piccoli. Basta registrare ogni giorno quanti coin entrano e quanti escono per ritoccare i prezzi a mano. Vedi [[Economia dei coin]].
