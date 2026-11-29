package animix.regole

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LottaTest {
    @Test
    fun `il catalogo ha tutti gli animali e gli attacchi`() {
        assertEquals(111, Catalogo.specie.size)
        assertEquals(79, Catalogo.attacchi.size)
        for (s in Catalogo.specie) {
            assertEquals(5, s.attacchi.size, s.nome)
            s.attacchi.forEach { Catalogo.attacco(it) }
        }
    }

    @Test
    fun `i tipi sono in cerchio`() {
        assertEquals(Regole.TIPO_FORTE, Catalogo.moltiplicatoreTipo(Tipo.ERBA, Tipo.ACQUA))
        assertEquals(Regole.TIPO_DEBOLE, Catalogo.moltiplicatoreTipo(Tipo.ACQUA, Tipo.ERBA))
        assertEquals(1.0, Catalogo.moltiplicatoreTipo(Tipo.ERBA, Tipo.URBANO))
        val giro = generateSequence(Tipo.ERBA) { Catalogo.forteContro(it) }.take(8).toList()
        assertEquals(Tipo.ERBA, giro.last())
        assertEquals(7, giro.take(7).toSet().size)
    }

    @Test
    fun `mille lotte a caso finiscono senza errori`() {
        val caso = Random(1)
        var vinteA = 0.0
        repeat(1000) {
            val squadra = { List(3) { Lottatore(Esemplare(Catalogo.specie.random(caso), caso.nextInt(1, 51))) } }
            val lotta = Lotta(Squadra(squadra(), IaEsperta(), Qte::ia), Squadra(squadra(), IaNpc(caso), Qte::ia), caso)
            val esito = lotta.gioca()
            assertTrue(esito in listOf(0.0, 0.5, 1.0))
            vinteA += esito
        }
        assertTrue(vinteA > 300, "l'IA esperta dovrebbe vincere spesso contro gli NPC: $vinteA")
    }

    @Test
    fun `esperienza e livelli`() {
        val e = Esemplare(Catalogo.specie("Trota"), 1)
        assertEquals(1, e.aggiungiXp(10))
        assertEquals(2, e.livello)
        e.aggiungiXp(1_000_000)
        assertEquals(Regole.LIVELLO_MAX, e.livello)
    }

    @Test
    fun `incontri secondo il posto`() {
        val caso = Random(2)
        repeat(200) {
            val s = Catalogo.incontro("Parchi", 10, caso)!!
            val dove = s.specie.dove.lowercase()
            assertTrue(dove.contains("parchi") || dove.contains("ovunque"), s.nome + ": " + s.specie.dove)
            assertTrue(!dove.contains("di notte"), "di giorno niente animali notturni: " + s.nome)
        }
    }

    @Test
    fun `il QTE lo fa chi viene colpito`() {
        fun danno(difesa: Double): Int {
            val a = Squadra(listOf(Lottatore(Esemplare(Catalogo.specie("Rana verde"), 20))), null, Qte::buono)
            val b = Squadra(listOf(Lottatore(Esemplare(Catalogo.specie("Riccio"), 20))), Ia { _, _ -> Azione.Salta }) { _, _, _ -> difesa }
            val lotta = Lotta(a, b, Random(5))
            lotta.inizioTurno()
            val prima = b.attivo.pv
            lotta.giocaTurno(Azione.Mossa(Catalogo.attacco("Onda")))
            return prima - b.attivo.pv
        }
        assertTrue(Catalogo.attacco("Onda").qte != null)
        assertTrue(danno(Regole.QTE_PERFETTO) < danno(Regole.QTE_BUONO))
        assertTrue(danno(Regole.QTE_BUONO) < danno(Regole.QTE_MANCATO))
        assertTrue(!Lotta.colpisceAvversario(Catalogo.attacco("Rovistare")))
    }
}
