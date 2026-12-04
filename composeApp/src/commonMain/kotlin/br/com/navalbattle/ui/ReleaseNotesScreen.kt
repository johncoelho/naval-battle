package br.com.navalbattle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.navalbattle.AppState
import br.com.navalbattle.Screen
import br.com.navalbattle.design.Naval
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t

/** Uma versão publicada e o resumo do que mudou nela, em uma linha por idioma. */
internal data class ReleaseNote(val version: String, val key: K)

/**
 * O que já foi publicado, da mais recente para a mais antiga — resumo curto de cada
 * versão, não o changelog técnico inteiro (esse fica em CHANGELOG.md, para quem lê
 * código). Cresce a cada release; ver [K] para o texto nos três idiomas.
 * Uma linha por minor (0.X.0): patch não ganha linha. Teste em ReleaseNotesTest.
 */
internal val releaseNotes = listOf(
    ReleaseNote("0.50.0", K.RN_V0500),
    ReleaseNote("0.49.0", K.RN_V0490),
    ReleaseNote("0.48.0", K.RN_V0480),
    ReleaseNote("0.47.0", K.RN_V0470),
    ReleaseNote("0.46.0", K.RN_V0460),
    ReleaseNote("0.45.0", K.RN_V0450),
    ReleaseNote("0.44.0", K.RN_V0440),
    ReleaseNote("0.43.0", K.RN_V0430),
    ReleaseNote("0.42.0", K.RN_V0420),
    ReleaseNote("0.41.0", K.RN_V0410),
    ReleaseNote("0.40.0", K.RN_V0400),
    ReleaseNote("0.39.0", K.RN_V0390),
    ReleaseNote("0.38.0", K.RN_V0380),
    ReleaseNote("0.37.0", K.RN_V0370),
    ReleaseNote("0.36.0", K.RN_V0360),
    ReleaseNote("0.35.0", K.RN_V0350),
    ReleaseNote("0.34.0", K.RN_V0340),
    ReleaseNote("0.33.0", K.RN_V0330),
    ReleaseNote("0.32.0", K.RN_V0320),
    ReleaseNote("0.31.0", K.RN_V0310),
    ReleaseNote("0.30.0", K.RN_V0300),
    ReleaseNote("0.29.0", K.RN_V0290),
    ReleaseNote("0.28.0", K.RN_V0280),
    ReleaseNote("0.27.0", K.RN_V0270),
    ReleaseNote("0.26.0", K.RN_V0260),
    ReleaseNote("0.25.0", K.RN_V0250),
    ReleaseNote("0.24.0", K.RN_V0240),
    ReleaseNote("0.23.0", K.RN_V0230),
    ReleaseNote("0.22.0", K.RN_V0220),
    ReleaseNote("0.21.0", K.RN_V0210),
    ReleaseNote("0.20.0", K.RN_V0200),
)

@Composable
fun ReleaseNotesScreen(state: AppState) {
    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenTopBar(t(K.RELEASE_NOTES_TITLE), "")
        Gap(18)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            releaseNotes.forEach { note ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Naval.surface2)
                        .border(1.dp, Naval.lineSoft)
                        .padding(14.dp)
                ) {
                    HudLabel(note.version, Naval.amberStrong)
                    Gap(6)
                    HudLabel(t(note.key), Naval.inkSoft)
                }
            }
        }

        Gap(14)
        SecondaryButton(t(K.BACK)) { state.screen = Screen.SETTINGS }
    }
}
