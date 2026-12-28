package com.dopromptaoplay.pacvara

/** Uma linha do placar. Guardada como texto: pontos, segundos, se zerou e o nome. */
data class Recorde(val nome: String, val pontos: Int, val segundos: Int, val zerou: Boolean)

const val TAMANHO_DO_NOME = 12

fun novoRecorde(nome: String, pontos: Int, segundos: Int, zerou: Boolean) =
    Recorde(nome.filterNot { it.isISOControl() }.trim().take(TAMANHO_DO_NOME).ifEmpty { "Capivara" }, pontos, segundos, zerou)

/** Mais pontos primeiro. No empate, ganha quem foi mais rápido. */
fun List<Recorde>.com(novo: Recorde) =
    (this + novo).sortedWith(compareByDescending<Recorde> { it.pontos }.thenBy { it.segundos }).take(10)

fun List<Recorde>.paraTexto() = joinToString("\n") { "${it.pontos};${it.segundos};${it.zerou};${it.nome}" }

fun lerRecordes(texto: String) = texto.lines().mapNotNull { linha ->
    // linha estragada fica de fora, sem derrubar o app
    runCatching {
        val (pontos, segundos, zerou, nome) = linha.split(";", limit = 4)
        Recorde(nome, pontos.toInt(), segundos.toInt(), zerou.toBoolean())
    }.getOrNull()
}

fun relogio(segundos: Int) = "${segundos / 60}:" + "${segundos % 60}".padStart(2, '0')
