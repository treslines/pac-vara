package com.dopromptaoplay.pacvara

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Transforma as notas de Sons.kt em som, com a mesma conta do HTML. Nenhum arquivo de áudio. */

const val TAXA = 22050 // amostras por segundo

fun gravarSom(notas: List<String>): ShortArray {
    val lista = notas.map { it.split(" ") }
    val fim = lista.maxOf { it[1].toFloat() + it[2].toFloat() }
    val gravacao = FloatArray((fim * TAXA).toInt() + 1)
    for ((i, n) in lista.withIndex()) {
        val (inicio, duracao, de, para, volume) = n.drop(1).map { it.toFloat() }
        gravacao.somarNota(n[0], inicio, duracao, de, para, volume, Random(i))
    }
    return gravacao.paraPcm()
}

fun gravarMusica(musica: Musica): ShortArray {
    val passo = 30f / musica.bpm // cada nota vale meio tempo
    val gravacao = FloatArray(((musica.vozes[0].split(" ").size - 3) * passo * TAXA).toInt())
    for (voz in musica.vozes) {
        val partes = voz.split(" ")
        val volume = partes[1].toFloat()
        val duracao = partes[2].toFloat() * passo
        partes.drop(3).forEachIndexed { i, nota ->
            if (nota == ".") return@forEachIndexed
            val f = frequencia(nota)
            gravacao.somarNota(partes[0], i * passo, duracao, f, f, volume, Random(i))
        }
    }
    return gravacao.paraPcm()
}

private val NOTAS = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

/** A4 é o lá de 440 hertz. */
fun frequencia(nota: String): Float {
    val semitons = NOTAS.indexOf(nota.dropLast(1)) - 9 + (nota.last().digitToInt() - 4) * 12
    return 440f * 2f.pow(semitons / 12f)
}

/** Soma uma nota na gravação. Ela começa forte e vai sumindo. */
private fun FloatArray.somarNota(
    onda: String, inicio: Float, duracao: Float, de: Float, para: Float, volume: Float, sorte: Random,
) {
    val total = (duracao * TAXA).toInt()
    val comeco = (inicio * TAXA).toInt()
    var fase = 0f
    var filtro = 0f
    for (i in 0 until total) {
        val p = i / total.toFloat()
        val f = de + (para - de) * p
        fase = (fase + f / TAXA) % 1f
        val valor = when (onda) {
            "ruido" -> {
                filtro += (sorte.nextFloat() * 2 - 1 - filtro) * minOf(1f, 6.28f * f / TAXA)
                filtro
            }
            "seno" -> seno(fase)
            "triangulo" -> 1 - 4 * abs(fase - 0.5f)
            "quadrada" -> if (fase < 0.5f) 1f else -1f
            "trompete" -> (seno(fase) + seno(fase * 2) / 2 + seno(fase * 3) / 3) / 1.5f
            else -> error("Onda desconhecida: $onda")
        }
        // o resto da divisão faz o fim da música emendar no começo
        this[(comeco + i) % size] += valor * minOf(1f, i / 80f) * (1 - p) * volume
    }
}

private fun seno(fase: Float) = sin(2 * PI.toFloat() * fase)

private fun FloatArray.paraPcm() = ShortArray(size) { (this[it].coerceIn(-1f, 1f) * 0.8f * Short.MAX_VALUE).toInt().toShort() }
