package it.softairtools.arbitroai

import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Misura la ricerca sulle domande confermate in tests/ (Marco + Test Regionale 1-2026). */
class EvalTest {
    @Test
    fun ricercaTrovaIlCommaGiusto() {
        val root = File(System.getProperty("repoRoot") ?: "..")
        val engine = SearchEngine(
            Corpus.parseJsonl(File(root, "corpus/figt_corpus.jsonl").readText()),
            Corpus.parseGlossario(File(root, "corpus/glossario.json").readText()),
        )
        val qs = listOf("tests/domande.jsonl", "tests/test_regionale_1_2026.jsonl")
            .flatMap { File(root, it).readLines().filter { l -> l.isNotBlank() } }
            .map { JSONObject(it) }
            .filter { !it.getString("stato").startsWith("escluso") && it.getJSONArray("riferimenti_attesi").length() > 0 }
        var top1 = 0; var top3 = 0; var top5 = 0
        for (q in qs) {
            val exp = q.getJSONArray("riferimenti_attesi").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            val ids = engine.search(q.getString("domanda"), k = 5).map { it.chunk.id }
            val pos = ids.indexOfFirst { it in exp }
            if (pos == 0) top1++
            if (pos in 0..2) top3++
            if (pos >= 0) top5++ else println("MANCATA: ${q.getString("id")} ${q.getString("domanda")} -> $ids")
        }
        println("EVAL N=${qs.size} top1=$top1 top3=$top3 top5=$top5")
        assertTrue("top5 sotto l'85%", top5 >= qs.size * 0.85)
    }
}
