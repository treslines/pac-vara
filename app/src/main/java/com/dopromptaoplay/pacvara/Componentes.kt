package com.dopromptaoplay.pacvara

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** As peças da interface: letra, ícone, painel, botões e campo do nome. */

val Creme = Color(0xFFFFF4DC)
val Cafe = Color(0xFF4A2A12)
val CafeClaro = Color(0xFF7A5A3A)
private val Madeira = Color(0xFF8A5227)
private val MadeiraEscura = Color(0xFF5B3418)
private val Mel = Color(0xFFD3A866)
private val Laranja = Color(0xFFFB923C)

/** Em russo o Android troca sozinho pela fonte da pasta font-ru. */
val Letra = FontFamily(Font(R.font.jogo_medio, FontWeight.SemiBold), Font(R.font.jogo_forte, FontWeight.ExtraBold))

/** Os desenhos do jogo, disponíveis para qualquer peça da tela. */
val LocalSprites = staticCompositionLocalOf<Sprites> { error("Faltou fornecer os sprites") }

/** Diminui a letra quando a tradução é comprida, em vez de quebrar a linha. */
@Composable
fun Texto(
    texto: String,
    modifier: Modifier = Modifier,
    tamanho: TextUnit = 18.sp,
    cor: Color = Cafe,
    forte: Boolean = true,
    lado: TextAlign = TextAlign.Center,
    linhas: Int = 1,
) = BasicText(
    text = texto,
    modifier = modifier,
    style = TextStyle(
        color = cor,
        fontFamily = Letra,
        fontWeight = if (forte) FontWeight.ExtraBold else FontWeight.SemiBold,
        fontSize = tamanho,
        lineHeight = tamanho * 1.3f,
        textAlign = lado,
        fontFeatureSettings = "tnum", // números da mesma largura, para o placar não tremer
    ),
    maxLines = linhas,
    autoSize = if (linhas == 1) TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = tamanho) else null,
)

@Composable
fun Icone(sprite: String, tamanho: Dp, modifier: Modifier = Modifier, descricao: String? = null) = Image(
    bitmap = LocalSprites.current.getValue(sprite)[0],
    contentDescription = descricao,
    modifier = modifier.size(tamanho),
    filterQuality = FilterQuality.None,
)

/** Um número com o seu ícone, como os pontos e o tempo. */
@Composable
fun Marcador(sprite: String, valor: String, descricao: String, modifier: Modifier = Modifier, cor: Color = Creme) = Row(
    modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "$descricao $valor" },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
) {
    Icone(sprite, 26.dp)
    Texto(valor, tamanho = 20.sp, cor = cor)
}

/** Painel de madeira e creme, com um desenho saindo por cima. */
@Composable
fun Painel(icone: String?, modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(26.dp)
    Box(modifier.widthIn(max = 340.dp).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .padding(top = if (icone == null) 0.dp else 38.dp)
                .fillMaxWidth()
                .background(MadeiraEscura, forma)
                .padding(bottom = 8.dp)
                .background(Creme, forma)
                .border(4.dp, Madeira, forma)
                .padding(start = 22.dp, end = 22.dp, top = if (icone == null) 20.dp else 32.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = conteudo,
        )
        if (icone != null) Icone(icone, 66.dp)
    }
}

enum class CorDoBotao(val frente: Color, val lado: Color, val texto: Color) {
    VERDE(Color(0xFF15803D), Color(0xFF0B5227), Color.White),
    VERMELHO(Color(0xFFC62F2F), Color(0xFF861B1B), Color.White),
    CALMO(Color(0xFFF6DDAE), Mel, Color(0xFF6B3A17)),
    NOITE(Color(0xFF24344F), Color(0xFF141F33), Color.White),
}

/** Botão grosso, que afunda quando a pessoa aperta. */
@Composable
private fun BotaoGrosso(aoTocar: () -> Unit, cor: CorDoBotao, modifier: Modifier, conteudo: @Composable () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    val apertado by toque.collectIsPressedAsState()
    Box(
        modifier = modifier
            .clickable(toque, indication = null, role = Role.Button, onClick = aoTocar)
            .padding(top = if (apertado) 4.dp else 0.dp)
            .background(cor.lado, CircleShape)
            .padding(bottom = if (apertado) 0.dp else 4.dp)
            .background(cor.frente, CircleShape),
        contentAlignment = Alignment.Center,
    ) { conteudo() }
}

@Composable
fun Botao(texto: String, aoTocar: () -> Unit, cor: CorDoBotao = CorDoBotao.VERDE, modifier: Modifier = Modifier) =
    BotaoGrosso(aoTocar, cor, modifier.heightIn(min = 52.dp)) {
        Texto(texto, Modifier.padding(horizontal = 20.dp, vertical = 9.dp), tamanho = 19.sp, cor = cor.texto)
    }

@Composable
fun BotaoRedondo(sprite: String, descricao: String, aoTocar: () -> Unit) =
    BotaoGrosso(aoTocar, CorDoBotao.NOITE, Modifier.size(width = 48.dp, height = 52.dp).semantics { contentDescription = descricao }) {
        Icone(sprite, 22.dp)
    }

@Composable
fun CampoDoNome(nome: String, dica: String, aoMudar: (String) -> Unit, aoTerminar: () -> Unit) {
    val toque = remember { MutableInteractionSource() }
    val focado by toque.collectIsFocusedAsState()
    BasicTextField(
        value = nome,
        onValueChange = { aoMudar(it.take(TAMANHO_DO_NOME)) },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = dica },
        singleLine = true,
        interactionSource = toque,
        textStyle = TextStyle(color = Cafe, fontFamily = Letra, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(Laranja),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { aoTerminar() }),
    ) { campo ->
        Box(
            modifier = Modifier
                .background(Color.White, CircleShape)
                .border(3.dp, if (focado) Laranja else Mel, CircleShape)
                .padding(horizontal = 20.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (nome.isEmpty()) Texto(dica, tamanho = 20.sp, cor = Color(0xFFA88B6B), forte = false)
            campo()
        }
    }
}
