package animix.regole

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PartitaTest {
    private val ora = 1_800_000_000_000L

    @Test
    fun `tutti gli animali degli npc esistono`() {
        for (a in Personaggi.strada + Personaggi.palestre.mapNotNull { it.custode }) a.animali.forEach { Catalogo.specie(it) }
        assertEquals(16, Personaggi.palestre.size)
        assertEquals(30, Missioni.tutte.size)
        Catalogo.avvistamento(100)
    }

    @Test
    fun `salvataggio e caricamento`() {
        val p = Partita.nuova("Roma", ora)
        p.iniziata = true
        p.aggiungiAnimale(Catalogo.specie("Rana verde"), 5)
        p.aggiungiAnimale(Catalogo.specie("Lepre"), 1)
        p.squadra[0].pettorina = true
        p.squadra[1].pv = 3
        p.compra(Oggetti.da("kit"))
        p.compra(Oggetti.da("lampada"))
        p.abilita[10] = Tipo.ACQUA
        p.uova += Uovo(Rarita.RARO, ora)
        val casa = p.palestre.getValue("casa_Roma")
        assertTrue(casa.mia)
        p.aggiungiDifensore(casa, p.squadra[1], ora)
        p.battuti += "luca"
        p.nota("Prova | con barra")

        val q = Partita.carica(p.salva())
        assertEquals(p.salva(), q.salva())
        assertEquals("Roma", q.nome)
        assertEquals("pasian-di-prato", q.zona)
        assertEquals(1, q.squadra.size)
        assertTrue(q.squadra[0].pettorina)
        assertEquals(1, q.palestre.getValue("casa_Roma").difensori.size)
        assertEquals("Blaze", q.palestre.getValue("casa_Blaze").proprietario)
        assertEquals("", q.palestre.getValue("castello").proprietario)
    }

    @Test
    fun `stipendio e stanchezza delle palestre`() {
        val p = Partita.nuova("Silvy", ora)
        p.aggiungiAnimale(Catalogo.specie("Passero"), 5)
        p.aggiungiAnimale(Catalogo.specie("Riccio"), 5)
        val g = p.palestre.getValue("casa_Silvy")
        p.aggiungiDifensore(g, p.squadra[1], ora)
        assertEquals(4, p.pendente(g, ora + Tempo.ORA))
        assertEquals(50, p.pendente(g, ora + 2 * Tempo.GIORNO))
        val d = g.difensori[0]
        p.aggiornaEnergia(d, ora + 10 * Tempo.ORA)
        assertEquals(0.75, d.energia, 1e-9)
        p.aggiungiOggetto("snack")
        p.nutri(d, "snack", ora + 10 * Tempo.ORA)
        assertEquals(1.0, d.energia, 1e-9)
        val prima = p.coin
        assertEquals(40, p.ritira(g, ora + 10 * Tempo.ORA))
        assertEquals(prima + 40, p.coin)
        // tetto di 50 al giorno: ne restano 10
        if (Tempo.giorno(ora + 11 * Tempo.ORA) == Tempo.giorno(ora + 10 * Tempo.ORA)) assertTrue(p.pendente(g, ora + 11 * Tempo.ORA) <= 10)
    }

    @Test
    fun `doppioni diventano esperienza`() {
        val p = Partita.nuova("Endy", ora)
        p.aggiungiAnimale(Catalogo.specie("Passero"), 5)
        val msg = p.aggiungiAnimale(Catalogo.specie("Passero"), 1)
        assertTrue(msg.contains("doppione"), msg)
        assertEquals(1, p.squadra.size)
        assertTrue(p.squadra[0].livello > 5)
    }

    @Test
    fun `missioni del giorno`() {
        val p = Partita.nuova("Endy", ora)
        val oggi = p.missioniDiOggi()
        assertEquals(3, oggi.size)
        val m = oggi.first { it.chiave != "tuttofare" }
        val prima = p.coin
        p.evento(m.chiave, m.quanti)
        assertTrue(m.id in p.completate)
        assertTrue(p.coin >= prima + m.coin)
    }

    @Test
    fun `lotta con oggetti e squadra che parte dal primo in piedi`() {
        val caso = Random(3)
        val a = Esemplare(Catalogo.specie("Rana verde"), 10).also { it.pv = 0 }
        val b = Esemplare(Catalogo.specie("Riccio"), 10)
        val sa = Squadra(listOf(Lottatore(a, pieno = false), Lottatore(b, pieno = false)), null, Qte::buono)
        assertEquals(1, sa.i)
        val lotta = Lotta(sa, Squadra(listOf(Lottatore(Esemplare(Catalogo.specie("Ratto"), 3))), IaNpc(caso), Qte::ia), caso)
        lotta.inizioTurno()
        lotta.a.attivo.pv = 1
        lotta.giocaTurno(Azione.Usa("Kit", 0.6, false))
        assertTrue(lotta.a.attivo.pv > 1 || !lotta.a.attivo.vivo)
    }
}
