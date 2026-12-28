package com.dopromptaoplay.pacvara

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/** Tudo que é pintado no Canvas. As medidas são em casas do labirinto, nunca em pixels. */

typealias Sprites = Map<String, List<ImageBitmap>>

val Fundo = Color(0xFF0B1220)
private val Raio = Color(0xFFFDE047)
private val Gota = Color(0xFFE0F2FE)
private val Vagalume = Color(0xFFD9F99D)
private val Luz = Color(0x33FBBF24)
private val Confete = listOf(0xFFEF4444, 0xFFFBBF24, 0xFF22C55E, 0xFF38BDF8, 0xFFEC4899, 0xFFFB923C).map { Color(it) }

private class Enfeite(val nome: String, val x: Float, val y: Float, val tamanho: Float)

private val ENFEITES = FASES.map { fase ->
    fase.enfeites.map { texto ->
        val partes = texto.split(" ")
        Enfeite(partes[0], partes[1].toFloat(), partes[2].toFloat(), partes[3].toFloat())
    }
}

/** Transforma as letras de Sprites.kt em imagens. */
fun criarSprites(): Sprites = SPRITES.mapValues { (_, quadros) ->
    quadros.map { linhas ->
        val pixels = linhas.flatMap { linha -> linha.map { CORES[it]?.toInt() ?: 0 } }.toIntArray()
        Bitmap.createBitmap(pixels, linhas[0].length, linhas.size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

private fun seno(valor: Double) = sin(valor).toFloat()

/** Desenha uma imagem quadrada com o centro em [centro], medida em pixels da tela. */
private fun DrawScope.carimbar(
    imagem: ImageBitmap, centro: Offset, lado: Float,
    espelhar: Boolean = false, giro: Float = 0f, pivo: Offset = centro, alfa: Float = 1f,
) = withTransform({
    if (giro != 0f) rotate(giro, pivo)
    if (espelhar) scale(-1f, 1f, centro)
}) {
    drawImage(
        image = imagem,
        dstOffset = IntOffset((centro.x - lado / 2).roundToInt(), (centro.y - lado / 2).roundToInt()),
        dstSize = IntSize(lado.roundToInt(), lado.roundToInt()),
        alpha = alfa,
        filterQuality = FilterQuality.None, // mantém os quadradinhos nítidos
    )
}

fun DrawScope.desenharJogo(jogo: Jogo, sprites: Sprites, letras: TextMeasurer, segundos: Double) {
    val t = size.width / COLUNAS // o tamanho da casa vem da tela, não é mais 24 pixels fixos
    val fase = FASES[jogo.fase]
    val pisca = segundos % 0.27 < 0.135

    fun imagem(nome: String) = sprites.getValue(nome).let { it[(segundos * 7.5).toLong().mod(it.size)] }
    fun meio(x: Float, y: Float) = Offset((x + 0.5f) * t, (y + 0.5f) * t)

    desenharParedes(fase, t, segundos)
    ENFEITES[jogo.fase].forEach { desenharEnfeite(it, sprites, t, segundos) }
    jogo.salto?.let { desenharSalto(it, imagem("peixinho"), t) }
    jogo.laranjas.forEach { carimbar(imagem("laranja"), meio(it.x.toFloat(), it.y.toFloat()), 0.54f * t) }
    jogo.peixe?.let {
        if (jogo.relogioPeixe > 2f || pisca) carimbar(imagem("peixe"), meio(it.x.toFloat(), it.y.toFloat()), 1.12f * t)
    }
    jogo.guloseima?.let {
        val flutua = seno(segundos * 4) * 0.06f
        if (it.resta > 2f || pisca) carimbar(imagem(it.sprite), meio(it.casa.x.toFloat(), it.casa.y + flutua), 0.92f * t)
    }
    jogo.coracao?.let {
        if (it.resta > 2f || pisca) carimbar(imagem(it.sprite), meio(it.casa.x.toFloat(), it.casa.y.toFloat()), (0.88f + seno(segundos * 8) * 0.1f) * t)
    }
    val choque = jogo.choque > 0f
    jogo.predadores.filter { it.sumido <= 0f }.forEach {
        val tremor = if (choque) seno(segundos * 60) * 0.06f else 0f
        carimbar(imagem(it.especie.sprite), meio(it.x + tremor, it.y), 1.12f * t, it.olhaParaEsquerda, alfa = if (choque) 0.55f else 1f)
    }
    val c = jogo.capivara
    val centro = meio(c.x, c.y)
    if (choque && (jogo.choque > 2f || pisca)) desenharChoque(centro, t, segundos)
    val pega = jogo.estado == Estado.PEGO || (jogo.estado == Estado.PERDEU && jogo.espera > 0f)
    carimbar(imagem(c.especie.sprite), centro, 1.12f * t, c.olhaParaEsquerda, giro = if (pega) jogo.espera * -515f else 0f)
    if (fase.cenario == Cenario.NOITE) desenharVagalumes(t, segundos)
    jogo.flutuantes.forEach { desenharFlutuante(it, letras, t) }
}

private fun DrawScope.desenharFlutuante(f: Flutuante, letras: TextMeasurer, t: Float) {
    val alfa = ((FLUTUA - f.tempo) * 3).coerceIn(0f, 1f)
    val texto = letras.measure(f.texto, TextStyle(fontFamily = Letra, fontWeight = FontWeight.ExtraBold, fontSize = (t * 0.62f).toSp()))
    val canto = Offset(
        x = ((f.x + 0.5f) * t - texto.size.width / 2f).coerceIn(0f, size.width - texto.size.width),
        y = (f.y + 0.4f - f.tempo) * t - texto.size.height / 2f,
    )
    drawText(texto, Fundo, canto, alfa, drawStyle = Stroke(t / 6, join = StrokeJoin.Round)) // contorno, para ler em qualquer fundo
    drawText(texto, Color(0xFFFDE68A), canto, alfa, drawStyle = Fill) // sem o Fill, o contorno de cima continua valendo
}

private fun DrawScope.desenharParedes(fase: Fase, t: Float, segundos: Double) {
    val borda = Color(fase.corBorda)
    val fio = t / 8
    fun aberta(x: Int, y: Int) = (fase.mapa.getOrNull(y)?.getOrNull(x) ?: '#') != '#'
    drawRect(Color(fase.corParede))
    fase.mapa.forEachIndexed { y, linha ->
        linha.forEachIndexed { x, letra ->
            val canto = Offset(x * t, y * t)
            if (letra != '#') {
                drawRect(Fundo, canto, Size(t + 1, t + 1)) // 1 pixel a mais para não sobrar risco entre as casas
            } else {
                desenharTextura(x, y, fase.cenario, borda, t, segundos)
                if (aberta(x, y - 1)) drawRect(borda, canto, Size(t, fio))
                if (aberta(x, y + 1)) drawRect(borda, canto + Offset(0f, t - fio), Size(t, fio))
                if (aberta(x - 1, y)) drawRect(borda, canto, Size(fio, t))
                if (aberta(x + 1, y)) drawRect(borda, canto + Offset(t - fio, 0f), Size(fio, t))
            }
        }
    }
}

/** A textura das paredes: onda, folha, bolha ou estrela. */
private fun DrawScope.desenharTextura(x: Int, y: Int, cenario: Cenario, cor: Color, t: Float, segundos: Double) {
    val sorte = (x * 7 + y * 13) % 10
    val u = t / 24
    fun bloco(dx: Float, dy: Float, largura: Float, altura: Float, alfa: Float) =
        drawRect(cor, Offset(x * t + dx * u, y * t + dy * u), Size(largura * u, altura * u), alpha = alfa)
    when (cenario) {
        Cenario.LAGOA -> repeat(4) { i ->
            val vai = seno(segundos * 1.5 + y) * 4
            bloco(4 + i * 4 + vai, 11 + seno(segundos * 3 + x + i * 1.6) * 2, 4f, 2f, 0.45f)
        }
        Cenario.MATA -> if (sorte < 7) {
            bloco(6f + sorte, 12f, 2f, 6f, 0.35f)
            bloco(9f + sorte + seno(segundos * 2 + x), 9f, 2f, 9f, 0.35f)
            bloco(12f + sorte, 13f, 2f, 5f, 0.35f)
        }
        Cenario.PANTANO -> if (sorte < 5) {
            val p = ((segundos * 0.4 + sorte / 5.0) % 1).toFloat()
            val centro = Offset(x * t + (6 + sorte * 3) * u, y * t + (18 - p * 12) * u)
            drawCircle(cor, (1 + p * 3) * u, centro, alpha = 1 - p, style = Stroke(1.5f * u))
        }
        Cenario.NOITE -> if (sorte < 6) {
            bloco(4f + sorte * 3, 6f + sorte * 2, 2f, 2f, 0.5f + 0.5f * seno(segundos * 2 + sorte * 2))
        }
    }
}

private fun DrawScope.desenharEnfeite(enfeite: Enfeite, sprites: Sprites, t: Float, segundos: Double) {
    val imagens = sprites.getValue(enfeite.nome)
    val lado = enfeite.tamanho * t
    val onda = seno(segundos * 1.5 + enfeite.x)
    val pula = enfeite.nome == "sapo" || enfeite.nome == "macaco"
    val pulo = if (pula) maxOf(0f, seno(segundos * 5 + enfeite.x)) * maxOf(0f, onda) * t / 8 else 0f
    val planta = enfeite.nome.startsWith("arvore") || enfeite.nome == "junco"
    val centro = Offset((enfeite.x + 0.5f) * t, (enfeite.y + 0.5f) * t - pulo)
    carimbar(
        imagem = imagens[(segundos * 1.5 + enfeite.x).toLong().mod(imagens.size)],
        centro = centro,
        lado = lado,
        giro = if (planta) onda * 3 else 0f, // gira pelo pé, como planta no vento
        pivo = centro + Offset(0f, lado / 2),
    )
}

private fun DrawScope.desenharSalto(salto: Salto, imagem: ImageBitmap, t: Float) {
    val p = salto.tempo / SALTO
    if (p < 1) {
        // o que está debaixo da água não aparece
        clipRect(bottom = salto.agua * t) {
            val x = salto.de + (salto.para - salto.de) * p
            val y = salto.agua + 0.4f - (salto.altura + 0.4f) * 4 * p * (1 - p)
            val paraEsquerda = salto.para < salto.de
            val giro = (p - 0.5f) * 115 * if (paraEsquerda) -1 else 1
            carimbar(imagem, Offset(x * t, y * t), 1.08f * t, paraEsquerda, giro)
        }
    }
    for ((x, tempo) in listOf(salto.de to salto.tempo, salto.para to salto.tempo - SALTO)) {
        if (tempo !in 0f..RESPINGO) continue
        val altura = seno(tempo / RESPINGO * PI)
        for (i in -3..3) {
            val canto = Offset((x + i * tempo * 0.36f) * t, (salto.agua - altura * (0.6f - abs(i) * 0.12f)) * t)
            drawRect(Gota, canto, Size(t / 10, t / 10))
        }
    }
}

private fun DrawScope.desenharVagalumes(t: Float, segundos: Double) = repeat(12) { i ->
    val x = (seno(segundos * 0.2 + i * 2.4) * 0.45f + 0.5f) * size.width
    val y = (seno(segundos * 0.27 + i * 1.7) * 0.45f + 0.5f) * size.height
    drawRect(Vagalume, Offset(x, y), Size(t / 10, t / 10), alpha = maxOf(0f, seno(segundos * 2 + i)) * 0.8f)
}

/** Seis raios em zigue-zague em volta da capivara. */
private fun DrawScope.desenharChoque(centro: Offset, t: Float, segundos: Double) {
    val giro = (segundos * 15).toLong() % 1000 * 0.5
    repeat(6) { i ->
        val pontos = listOf(0.46f to 0.0, 0.58f to 0.25, 0.67f to -0.1, 0.83f to 0.12).map { (raio, desvio) ->
            val angulo = i * PI / 3 + giro + desvio
            centro + Offset(cos(angulo).toFloat(), sin(angulo).toFloat()) * (raio * t)
        }
        drawPoints(pontos, PointMode.Polygon, Raio, strokeWidth = t / 16)
    }
}

/** Chega crescendo e balançando, como uma mola, com raios de luz girando atrás. */
fun DrawScope.desenharTrofeu(sprites: Sprites, segundos: Double) {
    val raio = size.minDimension / 2
    repeat(10) { i ->
        drawArc(
            Luz, startAngle = (i * 36 + segundos * 23).toFloat() % 360, sweepAngle = 17f, useCenter = true,
            topLeft = center - Offset(raio, raio), size = Size(raio * 2, raio * 2),
        )
    }
    val mola = (1 - exp(-4 * segundos) * cos(10 * segundos)).toFloat()
    carimbar(sprites.getValue("trofeu")[0], center, raio * mola, giro = seno(segundos * 2) * 3.5f)
}

/** Noventa papéis caindo do alto. */
fun DrawScope.desenharConfete(segundos: Double) = repeat(90) { i ->
    val u = size.width / 360
    val queda = (segundos * (70 + i * 37 % 60) - i * 53 % 400).toFloat() * u
    if (queda < 0) return@repeat
    val centro = Offset(
        x = i * 0.618f % 1 * size.width + seno(segundos * 2 + i) * 12 * u,
        y = queda % (size.height + 20 * u) - 10 * u,
    )
    withTransform({
        rotate(((segundos * 172 + i * 57) % 360).toFloat(), centro)
        scale(1f, seno(segundos * 5 + i), centro)
    }) {
        drawRect(Confete[i % Confete.size], centro - Offset(4 * u, 3 * u), Size(8 * u, 6 * u))
    }
}
