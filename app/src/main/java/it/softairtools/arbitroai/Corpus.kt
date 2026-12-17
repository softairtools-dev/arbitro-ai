package it.softairtools.arbitroai

import org.json.JSONObject

/** Una lettera/comma del regolamento (vedi corpus/README.md). */
data class Chunk(
    val id: String,
    val documento: String,
    val riferimento: String,
    val articoloTitolo: String?,
    val titolo: String?,
    val disciplina: String,          // PLR, PCR, entrambe
    val inVigore: Boolean,
    val testo: String,
    val varianti: Map<String, String>?, // comune / PLR / PCR
    val note: List<String>,
)

object Corpus {
    fun parseJsonl(text: String): List<Chunk> = text.lineSequence()
        .filter { it.isNotBlank() }
        .map { parse(JSONObject(it)) }
        .toList()

    private fun parse(o: JSONObject): Chunk {
        val v = o.optJSONObject("varianti")?.let { j -> j.keys().asSequence().associateWith { j.getString(it) } }
        val n = o.optJSONArray("note")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
        return Chunk(
            id = o.getString("id"),
            documento = o.getString("documento"),
            riferimento = o.getString("riferimento"),
            articoloTitolo = o.optString("articolo_titolo").takeIf { it.isNotEmpty() && it != "null" },
            titolo = o.optString("titolo").takeIf { it.isNotEmpty() && it != "null" },
            disciplina = o.getString("disciplina"),
            inVigore = o.optBoolean("in_vigore", true),
            testo = o.getString("testo"),
            varianti = v,
            note = n,
        )
    }

    /** Glossario: parola del parlato -> termini del regolamento. */
    fun parseGlossario(text: String): Map<String, List<String>> {
        val o = JSONObject(text)
        return o.keys().asSequence().filter { !it.startsWith("_") }.associateWith { k ->
            val a = o.getJSONArray(k); (0 until a.length()).map { a.getString(it) }
        }
    }
}
