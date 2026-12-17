package it.softairtools.arbitroai

/** Risposta dell'AI: indice (0-based) del comma usato nella lista, null se non è nel regolamento. */
data class RispostaAi(val indice: Int?, val testo: String, val grezza: String)

/** Prompt e lettura della risposta: Kotlin puro, testabile sulla JVM. */
object Prompt {
    const val SISTEMA = """Sei un arbitro esperto del regolamento FIGT di softair (PLR e PCR).
Rispondi SOLO usando i commi del regolamento che ti vengono dati. Non usare altre conoscenze.
Se nessun comma risponde davvero alla domanda, dillo: non indovinare e non dedurre regole che non ci sono.
Rispondi in italiano, in modo breve e chiaro, come parleresti a un giocatore in campo."""

    private const val MAX_CHARS = 900

    fun costruisci(domanda: String, commi: List<Chunk>, disciplina: String): String = buildString {
        append("COMMI DEL REGOLAMENTO:\n\n")
        commi.forEachIndexed { i, c ->
            var t = Lettura.testo(c, disciplina)
            if (t.length > MAX_CHARS) t = t.take(MAX_CHARS) + "…"
            append("[${i + 1}] ${c.riferimento}")
            c.articoloTitolo?.let { append(" (").append(it).append(")") }
            if (c.disciplina != "entrambe") append(" [solo ${c.disciplina}]")
            append("\n").append(t).append("\n\n")
        }
        if (disciplina != "tutte") append("La domanda riguarda il $disciplina.\n")
        append("DOMANDA: ").append(domanda.trim()).append("\n\n")
        append("Rispondi esattamente in questo formato:\n")
        append("FONTE: <numero del comma che risponde, oppure NESSUNA>\n")
        append("RISPOSTA: <una o due frasi; se FONTE è NESSUNA scrivi che il regolamento non lo prevede>")
    }

    private val reFonte = Regex("""FONTE\s*:\s*\[?\s*(\d+|NESSUN[AO])""", RegexOption.IGNORE_CASE)
    private val reRisposta = Regex("""RISPOSTA\s*:\s*(.+)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun analizza(out: String, n: Int): RispostaAi {
        val pulito = out.replace("*", "").trim()
        val f = reFonte.find(pulito)?.groupValues?.get(1)
        val idx = f?.toIntOrNull()?.minus(1)?.takeIf { it in 0 until n }
        val testo = reRisposta.find(pulito)?.groupValues?.get(1)?.trim()
            ?: pulito.lines().filterNot { it.trim().startsWith("FONTE", true) }.joinToString(" ").trim()
        return RispostaAi(idx, testo.ifBlank { "Non ho una risposta." }, out)
    }
}
