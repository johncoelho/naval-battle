package br.com.navalbattle.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import br.com.navalbattle.design.Naval
import br.com.navalbattle.design.NavalType
import br.com.navalbattle.design.drawAbilityIcon
import br.com.navalbattle.AppState
import br.com.navalbattle.game.Ability
import br.com.navalbattle.game.AdPhase
import br.com.navalbattle.game.AdPlace
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t
import br.com.navalbattle.game.Callout
import br.com.navalbattle.game.Tone
import kotlinx.coroutines.delay

/**
 * Véu de popup que engole o toque (#164): sem isto o toque fora do painel atravessa o véu escuro e aciona o botão da
 * tela de baixo. Não faz nada ao tocar (sem efeito visual); o fechamento fica nos botões e no voltar do sistema.
 */
@Composable
fun Modifier.consumeVeilTouch(): Modifier =
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}

/**
 * Área segura de toda tela e popup (edge-to-edge, Android 15+): recua o conteúdo das barras do
 * sistema e do recorte da câmera. O fundo (`Naval.bg`) continua indo até a borda; só o conteúdo
 * recua. Nunca usar `WindowInsets.systemBars` sozinho: ele não inclui o recorte, que em paisagem cai
 * por cima do conteúdo. O teclado fica de fora de propósito (não usar `safeDrawing`): o Android (pan)
 * e o iOS (`FocusableAboveKeyboard`) já sobem a tela, e somar o padding subiria duas vezes.
 */
@Composable
fun Modifier.navalSafeArea(): Modifier =
    windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))

/**
 * Painel de popup: largura toda no celular, no máximo [Naval.contentMaxWidth] em tela grande
 * (o véu continua cobrindo a tela inteira; o painel fica centralizado).
 */
fun Modifier.navalPanelWidth(): Modifier = widthIn(max = Naval.contentMaxWidth).fillMaxWidth()

@Composable
fun HudLabel(
    text: String,
    color: Color = Naval.muted,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Clip
) {
    Text(
        text.uppercase(), style = NavalType.monoSmall, color = color, modifier = modifier,
        maxLines = maxLines, softWrap = softWrap, overflow = overflow
    )
}

@Composable
fun PrimaryButton(
    text: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    onClick: () -> Unit
) {
    ButtonShell(
        modifier = modifier
            .background(if (enabled) Naval.amber else Naval.surface2)
            .clickable(enabled = enabled, onClick = onClick),
        big = big
    ) {
        Text(
            text.uppercase(),
            style = NavalType.button,
            color = if (enabled) Naval.amberInk else Naval.muted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        subtitle?.let {
            Text(
                it,
                style = NavalType.monoSmall,
                color = if (enabled) Naval.amberInk.copy(alpha = 0.7f) else Naval.muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    onClick: () -> Unit
) {
    ButtonShell(
        modifier = modifier
            .background(Naval.surface2)
            .border(BorderStroke(1.dp, Naval.line))
            .clickable(enabled = enabled, onClick = onClick),
        big = big
    ) {
        Text(
            text.uppercase(),
            style = NavalType.button,
            color = if (enabled) Naval.ink else Naval.muted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        subtitle?.let {
            Text(
                it,
                style = NavalType.monoSmall,
                color = Naval.muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }
    }
}

/**
 * Botão de anúncio premiado (#29): o [SecondaryButton] de sempre (título em cima à esquerda,
 * legenda embaixo à direita), abaixo da ação principal. Enquanto carrega ou confirma, a legenda
 * vira "Carregando anúncio…" / "Confirmando o prêmio…" e o botão não aceita outro toque.
 * Sem token novo.
 */
@Composable
fun AdButton(state: AppState, place: AdPlace, title: String, subtitle: String, onClick: () -> Unit) {
    val phase = state.adPhase(place)
    SecondaryButton(
        title,
        subtitle = when (phase) {
            AdPhase.LOADING -> t(K.AD_LOADING)
            AdPhase.CONFIRMING -> t(K.AD_CONFIRMING)
            AdPhase.IDLE -> subtitle
        },
        enabled = phase == AdPhase.IDLE,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    )
}

/**
 * Miolo comum de [PrimaryButton]/[SecondaryButton]: título alinhado à esquerda numa
 * linha, legenda alinhada à direita na linha de baixo, com espaço entre as duas —
 * empilhado em vez de lado a lado, porque título e legenda juntos na mesma linha
 * espremiam e quebravam de um jeito feio quando o botão era estreito (ex: o cartão
 * do carrossel do menu, com as setas tomando espaço dos lados).
 */
@Composable
private fun ButtonShell(modifier: Modifier, big: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (big) 22.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (big) 8.dp else 4.dp),
        content = content
    )
}

@Composable
fun ModeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(if (selected) Naval.surface3 else Color.Transparent)
            .border(BorderStroke(1.dp, if (selected) Naval.amber else Naval.line))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label.uppercase(),
            style = NavalType.mono,
            color = if (!enabled) Naval.muted.copy(alpha = 0.5f) else if (selected) Naval.amberStrong else Naval.muted
        )
    }
}

/**
 * Aba de navegação (loja): só texto e um sublinhado âmbar de 2dp na selecionada —
 * sem caixa, para não se confundir com o item equipado, que usa borda âmbar.
 */
@Composable
fun UnderlineTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label.uppercase(),
            style = NavalType.monoSmall,
            textAlign = TextAlign.Center,
            color = if (selected) Naval.amberStrong else Naval.muted,
            modifier = Modifier.padding(vertical = 10.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) Naval.amber else Naval.lineSoft)
        )
    }
}

@Composable
fun CalloutBanner(callout: Callout?, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<Callout?>(null) }

    LaunchedEffect(callout?.id) {
        // aviso retirado pela partida (o "Frota a postos" no primeiro toque)
        if (callout == null) visible = false
        if (callout != null) {
            current = callout
            visible = true
            // avisos com instrução ficam o tempo de serem lidos: 1,9s + 50ms por
            // caractere da legenda, até 5s; os "sticky" só saem no próximo aviso ou no toque
            if (!callout.sticky) {
                val readMs = if (callout.tone == Tone.INFO) (1900L + 50L * callout.sub.length).coerceIn(1900L, 5000L) else 1900L
                delay(readMs)
                visible = false
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut(),
        modifier = modifier
    ) {
        val c = current
        if (c != null) {
            val accent = when (c.tone) {
                Tone.HIT -> Naval.amberStrong
                Tone.SUNK -> Naval.danger
                Tone.SCAN -> Naval.greenBright
                Tone.MISS -> Naval.inkSoft
                Tone.INFO -> Naval.inkSoft
            }
            Column(
                modifier = Modifier
                    .background(Naval.bg.copy(alpha = 0.92f))
                    .border(BorderStroke(1.dp, accent))
                    .clickable { visible = false }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(c.main.uppercase(), style = NavalType.title, color = accent, textAlign = TextAlign.Center)
                Text(
                    c.sub, style = NavalType.monoSmall, color = Naval.inkSoft, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AbilityButton(
    ability: Ability,
    name: String,
    enabled: Boolean,
    selected: Boolean,
    cooldown: Int,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(if (selected) Naval.surface3 else Color.Transparent)
                .border(BorderStroke(1.5.dp, if (enabled) Naval.green else Naval.line))
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            val iconColor = when {
                selected -> Naval.amberStrong
                enabled -> Naval.greenBright
                else -> Naval.muted
            }
            Canvas(Modifier.size(26.dp)) {
                drawAbilityIcon(ability, center = Offset(size.width / 2f, size.height / 2f), size = size.minDimension, color = iconColor)
            }
            if (cooldown > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(18.dp)
                        .background(Naval.bg)
                        .border(BorderStroke(1.dp, Naval.muted)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$cooldown", style = NavalType.monoSmall, color = Naval.muted)
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(name.uppercase(), style = NavalType.monoSmall, color = if (enabled) Naval.inkSoft else Naval.muted)
    }
}
