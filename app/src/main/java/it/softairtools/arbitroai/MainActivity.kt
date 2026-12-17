package it.softairtools.arbitroai

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.textfield.TextInputEditText
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var engine: SearchEngine
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var disciplina = "tutte"
    private val adapter = HitAdapter { hit -> leggi(hit.chunk) }

    private lateinit var stato: TextView
    private lateinit var risposta: TextView
    private lateinit var scaricaAi: MaterialButton
    private var ai: Ai? = null
    private val bg = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private var richiesta = 0
    private lateinit var domanda: TextInputEditText

    private val voce = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val testo = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (testo.isNullOrBlank()) { stato.text = "Non ho sentito la domanda. Riprova." ; return@registerForActivityResult }
        domanda.setText(testo)
        cerca(testo, parla = true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        stato = findViewById(R.id.stato)
        risposta = findViewById(R.id.risposta)
        scaricaAi = findViewById(R.id.scaricaAi)
        scaricaAi.setOnClickListener { Modello.avviaDownload(this); controllaModello() }
        domanda = findViewById(R.id.domanda)

        val chunks = Corpus.parseJsonl(assets.open("figt_corpus.jsonl").bufferedReader().readText())
        val gloss = Corpus.parseGlossario(assets.open("glossario.json").bufferedReader().readText())
        engine = SearchEngine(chunks, gloss)
        tts = TextToSpeech(this, this)

        findViewById<RecyclerView>(R.id.risultati).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
        findViewById<MaterialButtonToggleGroup>(R.id.disciplina).addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            disciplina = when (id) { R.id.btnPlr -> "PLR"; R.id.btnPcr -> "PCR"; else -> "tutte" }
            adapter.disciplina = disciplina
            domanda.text?.toString()?.takeIf { it.isNotBlank() }?.let { cerca(it, parla = false) }
        }
        findViewById<MaterialButton>(R.id.microfono).setOnClickListener { ascolta() }
        findViewById<MaterialButton>(R.id.stop).setOnClickListener { tts?.stop() }
        domanda.setOnEditorActionListener { v, a, _ ->
            if (a == EditorInfo.IME_ACTION_SEARCH) { cerca(v.text.toString(), parla = true); true } else false
        }
        stato.text = "${chunks.count { it.inVigore }} regole caricate. Fai una domanda."
        controllaModello()
    }

    /** Download del modello e avvio dell'AI. Senza modello l'app funziona come prima (solo ricerca). */
    private fun controllaModello() {
        if (ai != null || isDestroyed) return
        val st = Modello.stato(this)
        when {
            st != null -> {
                scaricaAi.visibility = View.GONE; stato.text = st
                if (!st.startsWith("Download fallito")) ui.postDelayed({ controllaModello() }, 2000)
                else scaricaAi.visibility = View.VISIBLE
            }
            Modello.pronto(this) -> {
                scaricaAi.visibility = View.GONE
                stato.text = "Avvio l'AI (può volerci mezzo minuto)…"
                val path = Modello.file(this).absolutePath
                bg.execute {
                    try {
                        val a = Ai(path); a.avvia()
                        ui.post { ai = a; stato.text = "AI pronta (${a.backend}). Fai una domanda." }
                    } catch (t: Throwable) {
                        ui.post { stato.text = "AI non avviata: ${t.message}. Uso la sola ricerca." }
                    }
                }
            }
            else -> scaricaAi.visibility = View.VISIBLE
        }
    }

    private fun ascolta() {
        tts?.stop()
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Fai la tua domanda sul regolamento")
        }
        try { voce.launch(i) } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Riconoscimento vocale non disponibile: scrivi la domanda.", Toast.LENGTH_LONG).show()
        }
    }

    private fun cerca(q: String, parla: Boolean) {
        // Se la domanda nomina PLR o PCR, filtro automaticamente
        Lettura.disciplinaDaDomanda(q)?.let { d ->
            if (d != disciplina) {
                findViewById<MaterialButtonToggleGroup>(R.id.disciplina).check(if (d == "PLR") R.id.btnPlr else R.id.btnPcr)
                disciplina = d; adapter.disciplina = d
            }
        }
        val hits = engine.search(q, disciplina, k = if (ai != null) 10 else 5)
        val n = ++richiesta
        risposta.visibility = View.GONE
        adapter.submit(hits.take(5)); adapter.etichetta = "REGOLA PIÙ VICINA"
        val a = ai
        if (a != null && hits.isNotEmpty()) {
            tts?.stop()
            stato.text = "Ci penso…"
            val d = disciplina
            val t0 = System.currentTimeMillis()
            bg.execute {
                val r = try { a.rispondi(q, hits.map { it.chunk }, d) } catch (t: Throwable) { null }
                ui.post {
                    if (n != richiesta) return@post
                    if (r == null) { stato.text = "Errore dell'AI: mostro la ricerca."; return@post }
                    mostraAi(r, hits, parla, (System.currentTimeMillis() - t0) / 1000.0)
                }
            }
            return
        }
        if (hits.isEmpty()) {
            stato.text = "Non ho trovato nulla nel regolamento su questa domanda."
            if (parla) say("Non ho trovato nulla nel regolamento su questa domanda.")
            return
        }
        stato.text = "Controlla che la regola risponda davvero alla domanda."
        if (parla) say("La regola più vicina che ho trovato è: " + Lettura.perVoce(hits.first().chunk, disciplina))
    }

    private fun mostraAi(r: RispostaAi, hits: List<SearchEngine.Hit>, parla: Boolean, sec: Double) {
        val fonte = r.indice?.let { hits[it] }
        risposta.visibility = View.VISIBLE
        if (fonte != null) {
            val c = fonte.chunk
            risposta.text = r.testo + "\n\nFonte: " + c.riferimento.replace("Regolamento di Gioco PLR & PCR", "Reg. Gioco")
            adapter.submit(listOf(fonte) + hits.filter { it !== fonte }.take(4)); adapter.etichetta = "FONTE"
            stato.text = "Risposta in %.1f s. Controlla la fonte qui sotto.".format(sec)
            if (parla) say(r.testo + " Fonte: " + c.riferimento.replace("Art.", "Articolo").replace("lett.", "lettera"))
        } else {
            risposta.text = "NON TROVATO NEL REGOLAMENTO\n\n" + r.testo
            adapter.etichetta = "PIÙ VICINA (NON RISPONDE)"
            stato.text = "Risposta in %.1f s. Nessun comma risponde: qui sotto i più vicini.".format(sec)
            if (parla) say(r.testo)
        }
    }

    private fun leggi(c: Chunk) = say(Lettura.perVoce(c, disciplina))

    private fun say(t: String) {
        if (!ttsReady) { Toast.makeText(this, "Sintesi vocale non pronta", Toast.LENGTH_SHORT).show(); return }
        tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "arbitro")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale.ITALIAN)
            ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady) stato.text = "Voce italiana non installata: installala nelle impostazioni di sintesi vocale."
        }
    }

    override fun onDestroy() {
        tts?.shutdown(); ui.removeCallbacksAndMessages(null)
        bg.execute { ai?.chiudi() }; bg.shutdown()
        super.onDestroy()
    }
}

class HitAdapter(private val onTap: (SearchEngine.Hit) -> Unit) : RecyclerView.Adapter<HitAdapter.VH>() {
    private var items: List<SearchEngine.Hit> = emptyList()
    var disciplina = "tutte"
        set(v) { field = v; notifyDataSetChanged() }
    var etichetta = "REGOLA PIÙ VICINA"
        set(v) { field = v; notifyDataSetChanged() }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val badge: TextView = v.findViewById(R.id.badge)
        val rif: TextView = v.findViewById(R.id.rif)
        val testo: TextView = v.findViewById(R.id.testo)
    }

    fun submit(h: List<SearchEngine.Hit>) { items = h; notifyDataSetChanged() }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_hit, p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val c = items[i].chunk
        h.badge.visibility = if (i == 0) View.VISIBLE else View.GONE
        h.badge.text = etichetta
        h.itemView.setBackgroundResource(if (i == 0) R.drawable.card_top else R.drawable.card)
        h.rif.text = c.riferimento.replace("Regolamento di Gioco PLR & PCR", "Reg. Gioco") + (c.articoloTitolo?.let { " · $it" } ?: "") +
            (if (c.disciplina != "entrambe") " · solo ${c.disciplina}" else "")
        h.testo.text = Lettura.testo(c, disciplina) + (if (c.note.isNotEmpty()) "\n⚠ " + c.note.joinToString(" ") else "")
        h.itemView.setOnClickListener { onTap(items[i]) }
    }
}
