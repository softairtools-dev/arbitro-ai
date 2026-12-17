package it.softairtools.arbitroai

import java.text.Normalizer
import kotlin.math.ln

/**
 * Ricerca offline BM25 sul corpus, con espansione tramite glossario.
 * Parametri tarati sul set di test (tests/): vedi docs/architettura.md.
 */
class SearchEngine(chunks: List<Chunk>, private val glossario: Map<String, List<String>>) {

    data class Hit(val chunk: Chunk, val score: Double)

    private val docs = chunks.filter { it.inVigore }
    private val tfs: List<Map<String, Int>>
    private val lens: IntArray
    private val df = HashMap<String, Int>()
    private val avg: Double

    init {
        val tokenized = docs.map { c ->
            val head = "${c.articoloTitolo ?: ""} ${c.titolo ?: ""}"
            tokens(c.testo) + tokens(head) + tokens(head)   // titoli pesano doppio
        }
        tfs = tokenized.map { t -> t.groupingBy { it }.eachCount() }
        lens = tokenized.map { it.size }.toIntArray()
        tokenized.forEach { t -> t.toSet().forEach { df[it] = (df[it] ?: 0) + 1 } }
        avg = lens.average()
    }

    fun search(query: String, disciplina: String = "tutte", k: Int = 5): List<Hit> {
        val q = expand(query).toSet()
        val n = docs.size.toDouble()
        val out = ArrayList<Hit>()
        for (i in docs.indices) {
            val c = docs[i]
            if (disciplina != "tutte" && c.disciplina != "entrambe" && c.disciplina != disciplina) continue
            val tf = tfs[i]
            var s = 0.0
            for (t in q) {
                val f = tf[t] ?: continue
                val d = df[t]!!.toDouble()
                val idf = ln(1 + (n - d + 0.5) / (d + 0.5))
                s += idf * f * (K1 + 1) / (f + K1 * (1 - B + B * lens[i] / avg))
            }
            if (c.documento == "reg-gioco-plr-pcr") s *= 1.15
            if (s > 0) out.add(Hit(c, s))
        }
        return out.sortedByDescending { it.score }.take(k)
    }

    private fun expand(query: String): List<String> {
        val n = norm(query)
        val extra = glossario.filterKeys { Regex("\\b" + Regex.escape(norm(it)) + "\\b").containsMatchIn(n) }
            .values.flatten()
        return tokens(query) + splitUnknown(query) + extra.flatMap { tokens(it) }
    }

    /** Parole composte non presenti nel regolamento ("autoeliminazione") -> due parti note ("auto", "eliminazione"). */
    private fun splitUnknown(query: String): List<String> {
        val out = ArrayList<String>()
        for (w in Regex("[a-z0-9]+").findAll(norm(query)).map { it.value }) {
            if (w.length < 8 || stem(w) in df) continue
            for (i in 3 until w.length - 2) {
                val a = w.substring(0, i); val b = w.substring(i)
                if (a !in STOP && b.length >= 4 && stem(a) in df && stem(b) in df) { out += stem(a); out += stem(b); break }
            }
        }
        return out
    }

    companion object {
        const val B = 0.5
        const val K1 = 1.0
        const val STEM = 6
        private val STOP = ("il lo la i gli le un uno una di a da in con su per tra fra e o ed od che chi cui non si se del dello della dei degli delle al allo alla ai agli alle dal dallo dalla dai dagli dalle nel nello nella nei negli nelle sul sullo sulla sui sugli sulle è sono essere può possono puo deve devono come cosa quale quali qual quando dove quanto quanti quante ha hanno ho anche ma più piu essa esso suo sua suoi sue loro questo questa quello quella ogni c l d all dell nell sull ne mi ti ci vi")
            .split(" ").map { norm(it) }.toSet()

        fun norm(s: String): String =
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

        fun tokens(s: String): List<String> = Regex("[a-z0-9]+").findAll(norm(s)).map { it.value }
            .filter { it.length > 1 && it !in STOP }
            .map { stem(it) }
            .toList()

        fun stem(w: String) = if (w.length > STEM) w.substring(0, STEM) else w
    }
}
