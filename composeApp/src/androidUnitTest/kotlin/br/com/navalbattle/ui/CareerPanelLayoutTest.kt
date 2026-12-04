package br.com.navalbattle.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Cartão Carreira do relatório (#191): os textos das pontas saíam colados ("+173 NESTA PARTIDAFALTAM…").
 * Sem biblioteca de teste de interface no projeto, a trava lê o fonte: as duas linhas do `CareerPanel`
 * passam pela `CareerLine` (quebra com vão), nunca por uma `Row` com `SpaceBetween`. O visual é o caso
 * IA-09 do QA_TEST_PLAN.
 */
class CareerPanelLayoutTest {

    private fun fonte(): String {
        var dir: File? = File("").absoluteFile
        while (dir != null) {
            val f = File(dir, "src/commonMain/kotlin/br/com/navalbattle/ui/ResultScreen.kt")
            if (f.exists()) return f.readText().replace("\r\n", "\n")
            dir = dir.parentFile
        }
        error("ResultScreen.kt não encontrado a partir de ${File("").absolutePath}")
    }

    /** Corpo de uma função de topo: do cabeçalho até a primeira chave de fechamento na coluna zero. */
    private fun corpo(nome: String): String {
        val s = fonte()
        val inicio = s.indexOf("private fun $nome(")
        assertTrue(inicio >= 0, "função $nome sumiu do ResultScreen.kt")
        return s.substring(inicio, s.indexOf("\n}\n", inicio))
    }

    @Test
    fun asDuasLinhasDoCartaoUsamCareerLine() {
        val painel = corpo("CareerPanel")
        assertEquals(2, Regex("""\bCareerLine \{""").findAll(painel).count())
        assertFalse("SpaceBetween" in painel, "Row com SpaceBetween cola os textos do cartão Carreira")
    }

    @Test
    fun careerLineQuebraParaALinhaDeBaixo() {
        val linha = corpo("CareerLine")
        assertTrue("FlowRow(" in linha)
        assertTrue("fillMaxWidth()" in linha)
        assertTrue("horizontalArrangement = CareerSpread" in linha, "sem o vao reservado os textos podem se encostar")
        assertTrue("override val spacing = 12.dp" in fonte())
    }
}
