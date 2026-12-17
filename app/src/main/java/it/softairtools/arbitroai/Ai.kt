package it.softairtools.arbitroai

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File

/** Modello Gemma sul telefono: download una tantum, poi tutto offline. */
object Modello {
    const val NOME = "gemma-4-E2B-it.litertlm"
    const val URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/$NOME"
    private const val PREF = "modello"

    fun file(ctx: Context) = File(ctx.getExternalFilesDir(null), NOME)
    fun pronto(ctx: Context) = file(ctx).let { it.exists() && it.length() > 1_000_000_000L && downloadId(ctx) == -1L }

    fun downloadId(ctx: Context) = ctx.getSharedPreferences(PREF, 0).getLong("id", -1L)
    private fun setId(ctx: Context, id: Long) = ctx.getSharedPreferences(PREF, 0).edit().putLong("id", id).apply()

    fun avviaDownload(ctx: Context) {
        file(ctx).delete()
        val dm = ctx.getSystemService(DownloadManager::class.java)
        val req = DownloadManager.Request(Uri.parse(URL))
            .setTitle("Arbitro AI: modello Gemma")
            .setDescription("Download una tantum (~2,6 GB)")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(ctx, null, NOME)
        setId(ctx, dm.enqueue(req))
    }

    /** Stato del download: null se nessun download in corso. Chiude il download se finito. */
    fun stato(ctx: Context): String? {
        val id = downloadId(ctx); if (id == -1L) return null
        val dm = ctx.getSystemService(DownloadManager::class.java)
        dm.query(DownloadManager.Query().setFilterById(id)).use { c ->
            if (!c.moveToFirst()) { setId(ctx, -1L); return null }
            val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val got = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val tot = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            return when (st) {
                DownloadManager.STATUS_SUCCESSFUL -> { setId(ctx, -1L); null }
                DownloadManager.STATUS_FAILED -> { setId(ctx, -1L); "Download fallito: riprova con il Wi-Fi." }
                DownloadManager.STATUS_PAUSED -> "Download in pausa (rete?) ${mb(got)} di ${mb(tot)}"
                else -> "Scarico l'AI: ${mb(got)} di ${mb(tot)}" + if (tot > 0) " (${got * 100 / tot}%)" else ""
            }
        }
    }

    private fun mb(b: Long) = if (b <= 0) "?" else "%,d MB".format(b / 1_000_000)
}

class Ai(private val modelPath: String) {
    private var engine: Engine? = null
    var backend = "?"; private set

    /** Lento (fino a decine di secondi): chiamare da un thread in background. GPU, poi CPU. */
    fun avvia() {
        val tentativi = listOf<Pair<String, () -> Backend>>("GPU" to { Backend.GPU() }, "CPU" to { Backend.CPU() })
        var ultimo: Throwable? = null
        for ((nome, b) in tentativi) {
            try {
                val e = Engine(EngineConfig(modelPath = modelPath, backend = b(), maxNumTokens = 4096))
                e.initialize()
                engine = e; backend = nome; return
            } catch (t: Throwable) { Log.w("ArbitroAI", "Avvio $nome fallito", t); ultimo = t }
        }
        throw ultimo ?: IllegalStateException("Avvio AI fallito")
    }

    /** Bloccante: chiamare in background. Ogni domanda è una conversazione nuova. */
    fun rispondi(domanda: String, commi: List<Chunk>, disciplina: String): RispostaAi {
        val e = engine ?: error("AI non avviata")
        val prompt = Prompt.costruisci(domanda, commi, disciplina)
        val cfg = ConversationConfig(
            systemInstruction = Contents.of(Prompt.SISTEMA),
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        )
        val out = e.createConversation(cfg).use { it.sendMessage(Message.user(prompt)).toString() }
        Log.i("ArbitroAI", out)
        return Prompt.analizza(out, commi.size)
    }

    fun chiudi() { engine?.close(); engine = null }
}
