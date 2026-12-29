package com.dopromptaoplay.capiman

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.abs

private const val POLITICA_DE_PRIVACIDADE = "https://sites.google.com/view/capimanapp/home"
private val Marca = Color(0xFF172338)
private val NOMES_DAS_FASES = listOf(R.string.fase_lagoa, R.string.fase_mata, R.string.fase_pantano, R.string.fase_noite)
private val MEDALHAS = listOf(0xFFFBBF24, 0xFFC9D1DC, 0xFFE39A5B).map { Color(it) }

/** O que aparece em texto na tela. */
private data class Placar(
    val pontos: Int, val segundos: Int, val fase: Int, val vidas: Int, val estado: Estado, val acabou: Boolean,
)

private fun Jogo.placar() = Placar(
    pontos, tempo.toInt(), fase, vidas, estado,
    acabou = estado == Estado.VENCEU || (estado == Estado.PERDEU && espera <= 0f),
)

@Composable
fun TelaDoJogo(modelo: JogoViewModel, aoAvaliar: () -> Unit, aoSair: () -> Unit) {
    val jogo = modelo.jogo
    // O jogo é uma classe comum, então o Compose não percebe sozinho quando ele muda.
    // Estes dois estados avisam: um a cada quadro, para o desenho, e outro só quando o placar muda.
    var quadro by remember { mutableLongStateOf(0L) }
    var placar by remember(jogo) { mutableStateOf(jogo.placar()) }
    var confirmarSaida by rememberSaveable { mutableStateOf(false) }
    var verRecordes by rememberSaveable { mutableStateOf(false) }
    val sprites = remember { criarSprites() }
    val letras = rememberTextMeasurer()

    LaunchedEffect(jogo) {
        var anterior = withFrameNanos { it }
        while (true) {
            withFrameNanos { agora ->
                modelo.avancar(segundos = (agora - anterior) / 1_000_000_000f)
                anterior = agora
                quadro = agora
                placar = jogo.placar()
            }
        }
    }
    // fim de fase: mostra a avaliação só com o jogo parado e nenhuma janela aberta
    val podeAvaliar = modelo.avaliacao.pronta && placar.estado == Estado.PRONTO && !confirmarSaida && !verRecordes
    LaunchedEffect(podeAvaliar) { if (podeAvaliar) aoAvaliar() }

    val pedirParaSair = {
        jogo.pausar()
        confirmarSaida = true
    }
    BackHandler(onBack = pedirParaSair)

    CompositionLocalProvider(LocalSprites provides sprites) {
        Box(Modifier.fillMaxSize().background(Fundo).controlePorDedo(jogo::virar)) {
            BoxWithConstraints(
                // o teclado não empurra o labirinto, só o painel do nome
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)).padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val topo: @Composable (Modifier) -> Unit = { modifier ->
                    Topo(
                        placar, modelo.comSom, modifier,
                        aoPausar = { if (jogo.estado == Estado.PAUSADO) jogo.continuar() else jogo.pausar() },
                        aoVerRecordes = {
                            jogo.pausar()
                            verRecordes = true
                        },
                        aoTrocarSom = modelo::trocarSom,
                        aoSair = pedirParaSair,
                    )
                }
                val labirinto: @Composable (Modifier) -> Unit = { modifier ->
                    Box(modifier, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.aspectRatio(COLUNAS / LINHAS.toFloat()).clip(RoundedCornerShape(14.dp))) {
                            // ler o quadro aqui redesenha só o Canvas
                            desenharJogo(jogo, sprites, letras, segundos = quadro / 1_000_000_000.0)
                        }
                        if (!confirmarSaida && !verRecordes) Aviso(placar)
                    }
                }
                val parado = placar.estado == Estado.PRONTO || placar.estado == Estado.PAUSADO
                if (maxWidth > maxHeight) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.width(300.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            topo(Modifier.fillMaxWidth())
                            LinkDePrivacidade(visivel = parado)
                        }
                        labirinto(Modifier.weight(1f, fill = false))
                    }
                } else {
                    Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            topo(Modifier.fillMaxWidth())
                            Spacer(Modifier.height(14.dp))
                            labirinto(Modifier.weight(1f, fill = false))
                        }
                        LinkDePrivacidade(visivel = parado)
                    }
                }
            }
            if (placar.acabou) {
                TelaFinal(placar, segundos = { quadro / 1_000_000_000.0 }, aoPular = jogo::novoJogo) { nome ->
                    modelo.guardarRecorde(nome)
                    verRecordes = true
                }
            }
        }
        if (confirmarSaida) ConfirmarSaida(aoFicar = { confirmarSaida = false }, aoSair = aoSair)
        if (verRecordes) Recordes(modelo.recordes, modelo.recordeNovo, aoFechar = { verRecordes = false })
    }
}

@Composable
private fun Topo(
    placar: Placar,
    comSom: Boolean,
    modifier: Modifier,
    aoPausar: () -> Unit,
    aoVerRecordes: () -> Unit,
    aoTrocarSom: () -> Unit,
    aoSair: () -> Unit,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val pausado = placar.estado == Estado.PAUSADO
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Texto(stringResource(R.string.fase, placar.fase + 1), tamanho = 15.sp, cor = Color(0xFFFDBA74), lado = TextAlign.Start)
            Texto(stringResource(NOMES_DAS_FASES[placar.fase]), tamanho = 24.sp, cor = Creme, lado = TextAlign.Start)
        }
        BotaoRedondo(if (pausado) "tocar" else "pausa", stringResource(if (pausado) R.string.continuar else R.string.pausar), aoPausar)
        BotaoRedondo("trofeu", stringResource(R.string.placar), aoVerRecordes)
        BotaoRedondo(if (comSom) "som" else "mudo", stringResource(R.string.som), aoTrocarSom)
        BotaoRedondo("porta", stringResource(R.string.sair), aoSair)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val pilula = Modifier.weight(1f).background(Marca, CircleShape).padding(horizontal = 10.dp, vertical = 6.dp)
        Marcador("laranja", "${placar.pontos}", stringResource(R.string.pontos), pilula)
        Marcador("relogio", relogio(placar.segundos), stringResource(R.string.tempo), pilula)
        Marcador("coracao", "${placar.vidas}", stringResource(R.string.vidas), pilula)
    }
}

/** O Google pede a política também dentro do app. Só aparece com o jogo parado, mas o lugar fica guardado para o labirinto não pular. */
@Composable
private fun LinkDePrivacidade(visivel: Boolean) = Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
    if (!visivel) return@Box
    val navegador = LocalUriHandler.current
    Box(
        // sem navegador no aparelho não há o que abrir, e o jogo não pode cair por isso
        Modifier.fillMaxHeight().clip(CircleShape).clickable(role = Role.Button) { runCatching { navegador.openUri(POLITICA_DE_PRIVACIDADE) } }.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Texto(stringResource(R.string.privacidade), tamanho = 13.sp, cor = Color(0xFF8593AB), forte = false) }
}

@Composable
private fun Aviso(placar: Placar) {
    val (icone, titulo, dica) = when (placar.estado) {
        Estado.PRONTO -> Triple("capivara", NOMES_DAS_FASES[placar.fase], R.string.pronto)
        Estado.PAUSADO -> Triple("relogio", R.string.pausado, R.string.pausado_dica)
        Estado.PEGO -> Triple("capivara", R.string.pego, null)
        Estado.PASSOU -> Triple("trofeu", R.string.passou, null)
        Estado.JOGANDO, Estado.VENCEU, Estado.PERDEU -> return
    }
    Painel(icone, Modifier.padding(horizontal = 28.dp)) {
        Texto(stringResource(titulo), tamanho = 28.sp)
        if (dica != null) Texto(stringResource(dica), tamanho = 17.sp, forte = false)
        if (placar.estado == Estado.PEGO) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(placar.vidas) { Icone("coracao", 26.dp) }
            }
        }
    }
}

@Composable
private fun ConfirmarSaida(aoFicar: () -> Unit, aoSair: () -> Unit) = Dialog(aoFicar) {
    Painel("capivara") {
        Texto(stringResource(R.string.sair_titulo), tamanho = 26.sp)
        Texto(stringResource(R.string.sair_texto), Modifier.padding(top = 4.dp), tamanho = 17.sp, forte = false, linhas = 4)
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Botao(stringResource(R.string.sair), aoSair, CorDoBotao.VERMELHO, Modifier.weight(1f))
            Botao(stringResource(R.string.ficar), aoFicar, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Recordes(recordes: List<Recorde>, novo: Recorde?, aoFechar: () -> Unit) = Dialog(aoFechar) {
    Painel("trofeu") {
        Texto(stringResource(R.string.placar), tamanho = 28.sp)
        Column(Modifier.padding(vertical = 12.dp).weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (recordes.isEmpty()) Texto(stringResource(R.string.placar_vazio), forte = false, linhas = 3)
            recordes.forEachIndexed { i, recorde -> LinhaDoRecorde(i, recorde, destaque = recorde == novo) }
        }
        Botao(stringResource(R.string.fechar), aoFechar)
    }
}

@Composable
private fun LinhaDoRecorde(posicao: Int, recorde: Recorde, destaque: Boolean) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .background(if (destaque) Color(0xFFFBDFA6) else Color.Transparent, RoundedCornerShape(14.dp))
        .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    Box(Modifier.size(28.dp).background(MEDALHAS.getOrElse(posicao) { Color(0xFFF0DDBB) }, CircleShape), contentAlignment = Alignment.Center) {
        Texto("${posicao + 1}", tamanho = 14.sp)
    }
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Texto(recorde.nome, Modifier.weight(1f, fill = false), tamanho = 17.sp, forte = false, lado = TextAlign.Start)
        if (recorde.zerou) Icone("trofeu", 20.dp, descricao = stringResource(R.string.venceu))
    }
    Texto("${recorde.pontos}", tamanho = 17.sp)
    Texto(relogio(recorde.segundos), Modifier.width(42.dp), tamanho = 15.sp, cor = CafeClaro, forte = false, lado = TextAlign.End)
}

/** Fim de jogo ou vitória: pontos, tempo e o nome para o placar. Na vitória tem troféu e confete. */
@Composable
private fun TelaFinal(placar: Placar, segundos: () -> Double, aoPular: () -> Unit, aoSalvar: (String) -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    val inicio = rememberSaveable { segundos() }
    val venceu = placar.estado == Estado.VENCEU
    val sprites = LocalSprites.current
    Box(Modifier.fillMaxSize().background(Fundo.copy(alpha = if (venceu) 0.92f else 0.6f))) {
        if (venceu) Canvas(Modifier.matchParentSize()) { desenharConfete(segundos() - inicio) }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (venceu) Canvas(Modifier.weight(1f).fillMaxWidth()) { desenharTrofeu(sprites, segundos() - inicio) }
            Painel(if (venceu) null else "capivara", Modifier.verticalScroll(rememberScrollState())) {
                Texto(stringResource(if (venceu) R.string.venceu else R.string.perdeu), tamanho = 28.sp)
                Row(Modifier.padding(top = 6.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Marcador("laranja", "${placar.pontos}", stringResource(R.string.pontos), cor = Cafe)
                    Marcador("relogio", relogio(placar.segundos), stringResource(R.string.tempo), cor = Cafe)
                }
                CampoDoNome(nome, stringResource(R.string.nome), aoMudar = { nome = it }, aoTerminar = { aoSalvar(nome) })
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Botao(stringResource(R.string.pular), aoPular, CorDoBotao.CALMO, Modifier.weight(1f))
                    Botao(stringResource(R.string.salvar), { aoSalvar(nome) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Troca as setas do teclado: cada arrasto de 16 dp vira uma direção, sem precisar soltar o dedo. */
private fun Modifier.controlePorDedo(virar: (Direcao) -> Unit) = pointerInput(virar) {
    val minimo = 16.dp.toPx()
    var arrasto = Offset.Zero
    detectDragGestures(onDragStart = { arrasto = Offset.Zero }) { toque, quanto ->
        toque.consume()
        arrasto += quanto
        if (arrasto.getDistance() > minimo) {
            virar(
                when {
                    abs(arrasto.x) > abs(arrasto.y) && arrasto.x > 0 -> Direcao.DIREITA
                    abs(arrasto.x) > abs(arrasto.y) -> Direcao.ESQUERDA
                    arrasto.y > 0 -> Direcao.BAIXO
                    else -> Direcao.CIMA
                }
            )
            arrasto = Offset.Zero
        }
    }
}
