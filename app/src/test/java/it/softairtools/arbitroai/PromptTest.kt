package it.softairtools.arbitroai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTest {
    @Test fun leggeFonteNumerica() {
        val r = Prompt.analizza("FONTE: 3\nRISPOSTA: Sì, ma solo nelle PCR.", 10)
        assertEquals(2, r.indice); assertEquals("Sì, ma solo nelle PCR.", r.testo)
    }
    @Test fun leggeFonteConMarkdownEParentesi() {
        val r = Prompt.analizza("**FONTE:** [7]\n**RISPOSTA:** No.", 10)
        assertEquals(6, r.indice); assertEquals("No.", r.testo)
    }
    @Test fun nessunaFonte() {
        val r = Prompt.analizza("FONTE: NESSUNA\nRISPOSTA: Il regolamento non lo prevede.", 10)
        assertNull(r.indice); assertTrue(r.testo.contains("non lo prevede"))
    }
    @Test fun fonteFuoriLista() { assertNull(Prompt.analizza("FONTE: 14\nRISPOSTA: x", 10).indice) }
    @Test fun rispostaSenzaFormato() {
        val r = Prompt.analizza("Sì, si può.", 10)
        assertNull(r.indice); assertEquals("Sì, si può.", r.testo)
    }
}
