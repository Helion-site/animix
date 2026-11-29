"""Raccoglie tutti i riquadri "Proposta" del vault nella nota Proposte da confermare.md.

Uso: python elenca_proposte.py
"""
import datetime
import re
import sys
from pathlib import Path

V = Path(__file__).resolve().parent.parent / "Animix Vault"
SALTA = {"Proposte da confermare.md", "Bilanciamento.md", "Prova correzioni.md"}
ORDINE = ["Design", "Mondo", "Gameplay", "Economia", "Tabelle", "Tecnica", "."]


def riassunto(righe, massimo=170):
    codice = False
    for r in righe:
        t = r.strip()
        if t.startswith("```"):
            codice = not codice
            continue
        if codice or not t or t.startswith("|") or set(t) <= {"-", "|", " "}:
            continue
        t = re.sub(r"^(\d+\.|[-*])\s+", "", t)
        t = re.sub(r"\*\*|\[\[|\]\]|`", "", t)
        if len(t) > massimo:
            t = t[:massimo].rsplit(" ", 1)[0] + "…"
        return t
    return "(una tabella di numeri)"


proposte = []
for p in sorted(V.rglob("*.md")):
    if ".obsidian" in p.parts or p.name in SALTA:
        continue
    righe = p.read_text(encoding="utf-8").replace("\r\n", "\n").split("\n")
    for i, r in enumerate(righe):
        m = re.match(r"^> \[!tip\] Proposta:?\s*(.*)$", r)
        if not m:
            continue
        corpo = []
        for r2 in righe[i + 1:]:
            if not r2.startswith(">"):
                break
            corpo.append(r2[1:].lstrip())
        cartella = p.parent.name if p.parent != V else "."
        titolo = m.group(1).strip()
        if not titolo:
            titoli = [re.sub(r"^#+\s*", "", x) for x in righe[:i] if re.match(r"^#{2,3} ", x)]
            titolo = titoli[-1] if titoli else "Proposta"
        proposte.append((cartella, p.stem, titolo, riassunto(corpo)))

proposte.sort(key=lambda x: (ORDINE.index(x[0]) if x[0] in ORDINE else 99, x[1]))
oggi = datetime.date.today().strftime("%d/%m/%Y")
out = ["---", "tags: [animix, todo]", "---", "", "# Proposte da confermare", "",
       "> [!info] Elenco generato",
       f"> Tutte le **{len(proposte)} proposte** ancora aperte nel vault, al {oggi}. Spunta quelle che confermi. "
       "Per cambiarne una, scrivi accanto cosa vuoi.", ""]
n, nota_corrente = 0, None
for cartella, nota, titolo, testo in proposte:
    if nota != nota_corrente:
        out += ["", f"## [[{nota}]]", ""]
        nota_corrente = nota
    n += 1
    titolo = titolo[0].upper() + titolo[1:]
    out.append(f"- [ ] **{n}. {titolo}:** {testo}")
out.append("")
(V / "Proposte da confermare.md").write_text("\n".join(out), encoding="utf-8")
print(len(proposte))
if "--stampa" in sys.argv:
    print("\n".join(out))
