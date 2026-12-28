package com.dopromptaoplay.capiman

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/** As regras do jogo, em Kotlin puro. Aqui não entra nada de Android nem de Compose. */

const val COLUNAS = 15
const val LINHAS = 17

private const val CHOQUE = 6f // segundos dando choque depois de comer o peixe elétrico
private const val SUMIDO = 4f // segundos até o predador voltar
private const val PEIXE_ESPERA = 8f
private const val PEIXE_FICA = 9f
private const val GULOSEIMA_ESPERA = 5f
private const val GULOSEIMA_FICA = 7f
private const val CORACAO_FICA = 10f
private const val PAUSA_PEGO = 1.8f // tempo para mostrar que foi pega
private const val PAUSA_FASE = 2f // tempo para comemorar a fase
const val FLUTUA = 0.9f // quanto dura o "+200" na tela
const val SALTO = 1f // quanto dura o salto do peixinho da lagoa
const val RESPINGO = 0.4f

enum class Direcao(val dx: Int, val dy: Int) {
    PARADO(0, 0), CIMA(0, -1), BAIXO(0, 1), ESQUERDA(-1, 0), DIREITA(1, 0);

    fun oposta(outra: Direcao) = this != PARADO && dx == -outra.dx && dy == -outra.dy
}

enum class Estado { PRONTO, JOGANDO, PAUSADO, PEGO, PASSOU, VENCEU, PERDEU }

/** [velocidade] em casas por segundo. [atencao] é a chance de perseguir em vez de andar à toa. */
enum class Especie(val letra: Char, val sprite: String, val velocidade: Float, val atencao: Float) {
    CAPIVARA('C', "capivara", 5f, 0f),
    JACARE('J', "jacare", 3.25f, 0.5f),
    ONCA('O', "onca", 3.75f, 0.5f),
    ANACONDA('A', "anaconda", 4f, 0.7f),
    PIRANHA('P', "piranha", 3.25f, 0.2f),
}

/** Comida que dá pontos extras. */
enum class Guloseima(val sprite: String, val pontos: Int) {
    MACA("maca", 100), BANANAS("bananas", 150), MORANGO("morango", 200), MELANCIA("melancia", 250),
    MEL("mel", 300), SUSHI("sushi", 500), HAMBURGUER("hamburguer", 700),
}

data class Casa(val x: Int, val y: Int)

/** Alguma coisa que aparece no labirinto por um tempo. [resta] em segundos. */
class Surpresa(val sprite: String, val pontos: Int, val casa: Casa, var resta: Float)

/** O "+200" que sobe na tela. */
class Flutuante(val texto: String, val x: Float, val y: Float, var tempo: Float = 0f)

/** Posição em casas do mapa, não em pixels. */
class Bicho(val especie: Especie, val inicio: Casa, val velocidade: Float) {
    var x = inicio.x.toFloat()
    var y = inicio.y.toFloat()
    var direcao = Direcao.PARADO
    var proxima = Direcao.PARADO
    var olhaParaEsquerda = false
    var sumido = 0f
    val casa get() = Casa(x.roundToInt(), y.roundToInt())

    fun distancia(outra: Casa) = hypot(x - outra.x, y - outra.y)
    fun distancia(outro: Bicho) = hypot(x - outro.x, y - outro.y)

    fun voltarAoInicio() {
        x = inicio.x.toFloat()
        y = inicio.y.toFloat()
        direcao = Direcao.PARADO
        sumido = 0f
    }
}

/** O peixinho que pula na lagoa. É só enfeite, não muda o jogo. */
class Salto(val de: Float, val para: Float, val agua: Float, val altura: Float, var tempo: Float = 0f)

class Jogo(private val sorte: Random = Random.Default) {
    val laranjas = mutableSetOf<Casa>()

    /** Sons que aconteceram neste quadro. A tela toca e esvazia a lista. */
    val sons = mutableListOf<Som>()
    lateinit var capivara: Bicho
        private set
    var predadores = emptyList<Bicho>()
        private set
    var peixe: Casa? = null
        private set
    var relogioPeixe = PEIXE_ESPERA
        private set
    var choque = 0f
        private set
    var salto: Salto? = null
        private set
    private var relogioSalto = 1f

    var guloseima: Surpresa? = null
        private set
    private var esperaGuloseima = GULOSEIMA_ESPERA
    var coracao: Surpresa? = null
        private set
    private var jaTeveCoracao = false
    val flutuantes = mutableListOf<Flutuante>()

    /** Segundos jogados, sem contar as pausas. */
    var tempo = 0f
        private set

    /** Segundos parados para mostrar que foi pega ou que passou de fase. */
    var espera = 0f
        private set
    var fase = 0
        private set
    var pontos = 0
        private set
    var vidas = 3
        private set
    var estado = Estado.PRONTO
        private set

    init {
        novoJogo()
    }

    fun novoJogo() {
        pontos = 0
        tempo = 0f
        vidas = 3
        abrirFase(0)
    }

    fun abrirFase(numero: Int) {
        fase = numero
        vidas = maxOf(3, vidas) // fase nova, vidas novas; as extras continuam
        jaTeveCoracao = false
        laranjas.clear()
        laranjas += casasCom('.')
        posicionar()
    }

    private fun posicionar() {
        val bichos = Especie.entries.flatMap { especie ->
            // os predadores ficam um pouco mais rápidos a cada fase
            val extra = if (especie == Especie.CAPIVARA) 1f else 1f + fase * 0.01f
            casasCom(especie.letra).map { Bicho(especie, it, especie.velocidade * extra) }
        }
        capivara = bichos.first { it.especie == Especie.CAPIVARA }
        predadores = bichos - capivara
        peixe = null
        relogioPeixe = PEIXE_ESPERA
        choque = 0f
        salto = null
        guloseima = null
        esperaGuloseima = GULOSEIMA_ESPERA
        coracao = null
        flutuantes.clear()
        espera = 0f
        estado = Estado.PRONTO
    }

    fun virar(direcao: Direcao) {
        if (espera > 0f || estado == Estado.VENCEU || estado == Estado.PERDEU) return
        estado = Estado.JOGANDO
        capivara.proxima = direcao
    }

    fun pausar() {
        if (estado == Estado.JOGANDO) estado = Estado.PAUSADO
    }

    fun continuar() {
        if (estado == Estado.PAUSADO) estado = Estado.JOGANDO
    }

    /** Avança o jogo. [segundos] é o tempo real que passou desde o último quadro. */
    fun atualizar(segundos: Float) {
        // um engasgo do celular não pode virar um salto enorme no labirinto
        var falta = minOf(segundos, 0.25f)
        flutuantes.forEach { it.tempo += falta }
        flutuantes.removeAll { it.tempo > FLUTUA }
        if (espera > 0f) {
            espera -= falta
            if (espera <= 0f && estado == Estado.PEGO) posicionar()
            if (espera <= 0f && estado == Estado.PASSOU) abrirFase(fase + 1)
            return
        }
        while (falta > 0f && estado == Estado.JOGANDO) {
            val passo = minOf(falta, 0.05f)
            avancar(passo)
            falta -= passo
        }
    }

    private fun avancar(segundos: Float) {
        tempo += segundos
        // meia-volta na hora, sem esperar a próxima casa
        if (capivara.proxima.oposta(capivara.direcao)) capivara.direcao = capivara.proxima
        mover(capivara, segundos, ::decidirCapivara)
        choque = maxOf(0f, choque - segundos)
        cuidarDoPeixe(segundos)
        cuidarDoSalto(segundos)
        cuidarDaGuloseima(segundos)
        cuidarDoCoracao(segundos)
        for (predador in predadores) {
            if (predador.sumido > 0f) {
                predador.sumido -= segundos
                if (predador.sumido <= 0f) {
                    // só volta se a capivara não estiver em cima
                    if (capivara.distancia(predador.inicio) > 3f) predador.voltarAoInicio() else predador.sumido = 0.1f
                }
                continue
            }
            mover(predador, segundos, ::decidirPredador)
            if (predador.distancia(capivara) >= 0.7f) continue
            if (choque > 0f) {
                predador.sumido = SUMIDO
                ganhar(200, predador.x, predador.y)
                sons += Som.ZAP
                continue
            }
            vidas--
            sons += Som.PEGO
            choque = 0f
            estado = if (vidas > 0) Estado.PEGO else Estado.PERDEU
            espera = PAUSA_PEGO
            return
        }
        if (laranjas.isEmpty()) {
            choque = 0f
            if (fase < FASES.lastIndex) {
                estado = Estado.PASSOU
                espera = PAUSA_FASE
                sons += Som.PASSOU
            } else {
                estado = Estado.VENCEU
                sons += Som.TROFEU
            }
        }
    }

    private fun ganhar(valor: Int, x: Float, y: Float) {
        pontos += valor
        flutuantes += Flutuante("+$valor", x, y)
    }

    /** Uma casa livre qualquer, longe da capivara. */
    private fun casaLonge() = casasLivres().filter { capivara.distancia(it) > 4f }.random(sorte)

    private fun cuidarDaGuloseima(segundos: Float) {
        val atual = guloseima
        if (atual == null) {
            esperaGuloseima -= segundos
            if (esperaGuloseima > 0f) return
            esperaGuloseima = GULOSEIMA_ESPERA
            guloseima = Guloseima.entries.random(sorte).let { Surpresa(it.sprite, it.pontos, casaLonge(), GULOSEIMA_FICA) }
            return
        }
        atual.resta -= segundos
        if (capivara.distancia(atual.casa) < 0.7f) {
            ganhar(atual.pontos, atual.casa.x.toFloat(), atual.casa.y.toFloat())
            sons += Som.GULOSEIMA
            guloseima = null
        } else if (atual.resta <= 0f) {
            guloseima = null
        }
    }

    /** Aparece uma vez por fase, quando falta um quarto das laranjas. */
    private fun cuidarDoCoracao(segundos: Float) {
        if (!jaTeveCoracao && laranjas.size <= casasCom('.').size / 4) {
            jaTeveCoracao = true
            coracao = Surpresa("coracao", 0, casaLonge(), CORACAO_FICA)
        }
        val atual = coracao ?: return
        atual.resta -= segundos
        if (capivara.distancia(atual.casa) < 0.7f) {
            vidas++
            flutuantes += Flutuante("+1 ♥\uFE0E", atual.casa.x.toFloat(), atual.casa.y.toFloat())
            sons += Som.VIDA
            coracao = null
        } else if (atual.resta <= 0f) {
            coracao = null
        }
    }

    private fun cuidarDoPeixe(segundos: Float) {
        relogioPeixe -= segundos
        val atual = peixe
        if (atual != null && capivara.distancia(atual) < 0.7f) {
            peixe = null
            relogioPeixe = PEIXE_ESPERA
            choque = CHOQUE
            ganhar(50, atual.x.toFloat(), atual.y.toFloat())
            sons += Som.PEIXE
        } else if (relogioPeixe <= 0f) {
            peixe = if (atual == null) casaLonge() else null
            relogioPeixe = if (peixe == null) PEIXE_ESPERA else PEIXE_FICA
        }
    }

    private fun cuidarDoSalto(segundos: Float) {
        val saltos = FASES[fase].saltos
        val atual = salto
        if (atual != null) {
            val antes = atual.tempo
            atual.tempo += segundos
            if (antes < SALTO && atual.tempo >= SALTO) sons += Som.AGUA
            if (atual.tempo > SALTO + RESPINGO) {
                salto = null
                relogioSalto = 1f + sorte.nextFloat() * 2.5f
            }
        } else if (saltos.isNotEmpty()) {
            relogioSalto -= segundos
            if (relogioSalto > 0f) return
            val (a, b, agua, altura) = saltos.random(sorte).split(" ").map { it.toFloat() }
            salto = if (sorte.nextBoolean()) Salto(a, b, agua, altura) else Salto(b, a, agua, altura)
            sons += Som.AGUA
        }
    }

    /** Anda a distância pedida, parando no centro de cada casa para decidir o próximo passo. */
    private fun mover(bicho: Bicho, segundos: Float, decidir: (Bicho) -> Unit) {
        var falta = bicho.velocidade * segundos
        while (falta > 0f) {
            val casa = bicho.casa
            val fora = abs(bicho.x - casa.x) + abs(bicho.y - casa.y)
            if (fora < 0.0001f) {
                bicho.x = casa.x.toFloat()
                bicho.y = casa.y.toFloat()
                decidir(bicho)
                if (bicho.direcao == Direcao.PARADO) return
            }
            val passo = minOf(falta, ateOProximoCentro(bicho))
            bicho.x += bicho.direcao.dx * passo
            bicho.y += bicho.direcao.dy * passo
            if (bicho.direcao.dx != 0) bicho.olhaParaEsquerda = bicho.direcao.dx < 0
            falta -= passo
        }
    }

    private fun ateOProximoCentro(bicho: Bicho): Float {
        val casa = bicho.casa
        // positivo se já passou do centro da casa, negativo se ainda não chegou nele
        val passou = (bicho.x - casa.x) * bicho.direcao.dx + (bicho.y - casa.y) * bicho.direcao.dy
        return if (passou < -0.0001f) -passou else 1f - passou
    }

    private fun decidirCapivara(c: Bicho) {
        if (livre(c, c.proxima)) c.direcao = c.proxima
        if (!livre(c, c.direcao)) c.direcao = Direcao.PARADO
        if (laranjas.remove(c.casa)) {
            pontos += 10
            sons += Som.LARANJA
        }
    }

    private fun decidirPredador(p: Bicho) {
        // a anaconda fica de tocaia: só ataca quando a capivara chega perto
        if (p.especie == Especie.ANACONDA && choque <= 0f && p.distancia(capivara) > 5f) {
            p.direcao = Direcao.PARADO
            return
        }
        val livres = Direcao.entries.filter { it != Direcao.PARADO && livre(p, it) }
        val opcoes = livres.filterNot { it.oposta(p.direcao) }.ifEmpty { livres } // meia-volta só em beco sem saída
        // a onça mira na frente da capivara; os outros miram nela
        val frente = if (p.especie == Especie.ONCA) 3 else 0
        val alvoX = capivara.x + capivara.direcao.dx * frente
        val alvoY = capivara.y + capivara.direcao.dy * frente
        val ate = { d: Direcao -> hypot(p.x + d.dx - alvoX, p.y + d.dy - alvoY) }
        p.direcao = when {
            choque > 0f -> opcoes.maxBy(ate)
            sorte.nextFloat() < p.especie.atencao + fase * 0.03f -> opcoes.minBy(ate)
            else -> opcoes.random(sorte)
        }
    }

    /** Resume a partida em um texto curto, para guardar no celular. Partida terminada vira texto vazio. */
    fun salvar(): String = when (estado) {
        Estado.VENCEU, Estado.PERDEU -> ""
        Estado.PASSOU -> "${fase + 1};$pontos;${maxOf(3, vidas)};$tempo;false;"
        else -> "$fase;$pontos;$vidas;$tempo;$jaTeveCoracao;" + laranjas.joinToString(" ") { "${it.x},${it.y}" }
    }

    /** Volta para a partida salva, com os bichos no início da fase. Se ela estiver estragada, começa outra. */
    fun restaurar(texto: String) {
        runCatching { lerPartida(texto) }.onFailure { novoJogo() }
    }

    private fun lerPartida(texto: String) {
        val partes = texto.split(";")
        if (partes.size != 6) return
        abrirFase(partes[0].toInt())
        pontos = partes[1].toInt()
        vidas = partes[2].toInt()
        tempo = partes[3].toFloat()
        jaTeveCoracao = partes[4].toBoolean()
        if (partes[5].isEmpty()) return // fase nova, com todas as laranjas
        laranjas.clear()
        laranjas += partes[5].split(" ").map { it.split(",").let { (x, y) -> Casa(x.toInt(), y.toInt()) } }
    }

    private fun livre(bicho: Bicho, direcao: Direcao) =
        FASES[fase].mapa[bicho.casa.y + direcao.dy][bicho.casa.x + direcao.dx] != '#'

    private fun casasCom(letra: Char) = casasLivres().filter { FASES[fase].mapa[it.y][it.x] == letra }

    private fun casasLivres() = FASES[fase].mapa.flatMapIndexed { y, linha ->
        linha.indices.filter { linha[it] != '#' }.map { x -> Casa(x, y) }
    }
}
