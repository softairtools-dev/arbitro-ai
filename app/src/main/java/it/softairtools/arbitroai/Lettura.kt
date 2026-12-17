package it.softairtools.arbitroai

/** Costruisce il testo da leggere a voce per una voce, filtrato per disciplina. */
object Lettura {
    fun testo(c: Chunk, disciplina: String): String {
        val v = c.varianti
        val corpo = if (v != null && disciplina != "tutte") {
            listOfNotNull(v["comune"], v[disciplina]).joinToString("\n")
        } else c.testo
        return corpo.replace(Regex("^(PLR|PCR)\\s*:\\s*", RegexOption.MULTILINE), "")
    }

    fun perVoce(c: Chunk, disciplina: String): String {
        val rif = c.riferimento.replace("Art.", "Articolo").replace("lett.", "lettera").replace("Ed.", "edizione")
        val note = if (c.note.isNotEmpty()) " " + c.note.joinToString(" ") else ""
        return "$rif. ${testo(c, disciplina)}$note"
    }
}
