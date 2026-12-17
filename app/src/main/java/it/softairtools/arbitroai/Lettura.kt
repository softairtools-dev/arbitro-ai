package it.softairtools.arbitroai

/** Costruisce il testo da leggere a voce per una voce, filtrato per disciplina. */
object Lettura {
    fun testo(c: Chunk, disciplina: String): String {
        val v = c.varianti
        val corpo = if (v != null && disciplina != "tutte") {
            listOfNotNull(v["comune"], v[disciplina]).joinToString("\n")
        } else c.testo
        val pulito = corpo
            .replace(Regex("(?m)^\\s*[-–•]\\s*$"), "")          // trattini rimasti soli
            .replace(Regex("\n{2,}"), "\n").trim()
        // Con un filtro attivo il prefisso PLR:/PCR: è superfluo; con "Tutte" lo rendo esplicito
        return if (disciplina != "tutte") pulito.replace(Regex("(?m)^(PLR|PCR)\\s*:\\s*"), "")
        else pulito.replace(Regex("(?m)^(PLR|PCR)\\s*:\\s*"), "Per il $1: ")
    }

    fun perVoce(c: Chunk, disciplina: String): String {
        val rif = c.riferimento.replace("Art.", "Articolo").replace("lett.", "lettera").replace("Ed.", "edizione")
        val note = if (c.note.isNotEmpty()) " " + c.note.joinToString(" ") else ""
        return "$rif. ${testo(c, disciplina)}$note"
    }

    /** Disciplina citata nella domanda ("...in una PCR?"), se c'è una sola. */
    fun disciplinaDaDomanda(q: String): String? {
        val n = SearchEngine.norm(q)
        val plr = Regex("\\b(plr|lungo raggio)\\b").containsMatchIn(n)
        val pcr = Regex("\\b(pcr|corto raggio)\\b").containsMatchIn(n)
        return when { plr && !pcr -> "PLR"; pcr && !plr -> "PCR"; else -> null }
    }
}
