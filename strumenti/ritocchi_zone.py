"""Ritocchi a mano delle parti aperte delle zone (dopo zone_aperte.py).

Per ogni zona: "tieni" = le parti che contano. Tutto il resto si chiude, tranne i percorsi tra le zone,
le cose del gioco, i punti da collegare e le vie che servono per collegare le parti tenute.
"chiudi" = un pezzo da chiudere; "apri" = un pezzo da aprire.
I riquadri sono in coordinate vere (nord, ovest, sud, est), così restano giusti anche se cambia la mappa.
Li ha segnati Claude guardando ogni zona: si cambiano qui.
"""

RITOCCHI = {
    "udine-centro": [
        ("tieni", (46.068203, 13.227710, 46.058478, 13.240333), "il centro storico, con il Castello e le cose del gioco"),
        ("tieni", (46.069560, 13.218971, 46.066394, 13.225444), "le porte del Malignani e dello Zanon"),
        ("tieni", (46.072048, 13.240657, 46.069560, 13.244865), "la porta del Copernico"),
        ("tieni", (46.063680, 13.221560, 46.058478, 13.227710), "Parco Moretti, che ha la sua mappa"),
    ],
    "parco-moretti": [
        ("tieni", (46.062776, 13.222054, 46.058705, 13.227750), "il parco, le case di Endy e Xenom e la fermata"),
        ("tieni", (46.063500, 13.220500, 46.061510, 13.222054), "il Bosco in città, con la chest"),
    ],
    "parco-stazione": [
        ("tieni", (46.058510, 13.238780, 46.055434, 13.248618), "la stazione, i binari, l'autostazione e Piazzale D'Annunzio"),
        ("tieni", (46.052720, 13.242663, 46.050730, 13.245123), "il parco piccolo"),
        ("tieni", (46.052720, 13.244993, 46.051363, 13.247712), "la casa di Silvy, Rita e il parcheggio (senza il corridoio in fondo)"),
    ],
    "parco-stadio": [
        ("tieni", (46.083957, 13.197554, 46.078801, 13.203382), "lo stadio, i parcheggi vicini e il palasport"),
        ("tieni", (46.080972, 13.204742, 46.079072, 13.207267), "il Parco Ardito Desio"),
    ],
    "pasian-di-prato": [
        ("tieni", (46.053000, 13.189659, 46.048386, 13.196649), "Parco Missio, la casa di Roma, Toni e la fermata"),
        ("tieni", (46.049200, 13.185000, 46.047572, 13.188106), "il Parco Mulino dei Palma"),
        ("tieni", (46.046487, 13.185000, 46.044587, 13.191213), "il Canale Passons con Meni e la fattoria di Catine"),
        ("tieni", (46.045130, 13.195872, 46.042009, 13.201696), "la piscina e Santa Caterina"),
    ],
    "citta-fiera": [
        ("tieni", (46.088243, 13.177274, 46.083087, 13.184657), "il centro commerciale e i parcheggi"),
        ("tieni", (46.091500, 13.182325, 46.087158, 13.188931), "la Fiera di Udine"),
        ("tieni", (46.086615, 13.184268, 46.081513, 13.189980), "il Parco del Cormor"),
        ("tieni", (46.088515, 13.175331, 46.087565, 13.178051), "la chest sul Canale Ledra"),
    ],
    "gorizia": [
        ("tieni", (45.943846, 13.602459, 45.942715, 13.605042), "la chest vicino all'Isonzo"),
        ("tieni", (45.946334, 13.616668, 45.944524, 13.619252), "la chest nel parco"),
        ("tieni", (45.941132, 13.616668, 45.939775, 13.619252), "l'allenatore in centro"),
    ],
    "gorizia-stazione": [
        ("tieni", (45.935387, 13.604267, 45.931769, 13.608401), "la stazione e il piazzale"),
        ("chiudi", (45.933669, 13.604267, 45.931769, 13.605688), "il grande campo accanto alla stazione: vuoto"),
    ],
    "gorizia-parco-casa": [
        ("tieni", (45.939097, 13.612793, 45.936564, 13.616926), "il parco della Rimembranza"),
        ("tieni", (45.936925, 13.612018, 45.934030, 13.615635), "la casa di Blaze, Maren e Shay"),
    ],
}
