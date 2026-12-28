package com.dopromptaoplay.capiman

import java.io.File
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JogoTest {
    /** Joga meio segundo para a esquerda e devolve quantas casas a capivara andou. */
    private fun casasEmMeioSegundo(quadrosPorSegundo: Int): Float {
        val jogo = Jogo(Random(1))
        val inicio = jogo.capivara.x
        jogo.virar(Direcao.ESQUERDA)
        repeat(quadrosPorSegundo / 2) { jogo.atualizar(1f / quadrosPorSegundo) }
        return inicio - jogo.capivara.x
    }

    @Test
    fun `anda igual em telas de 60, 90 e 120 hertz`() {
        for (hertz in listOf(60, 90, 120)) assertEquals(2.5f, casasEmMeioSegundo(hertz), 0.01f)
    }

    @Test
    fun `em toda fase da para alcancar todas as laranjas e nao ha beco sem saida`() {
        val direcoes = Direcao.entries.drop(1)
        FASES.forEachIndexed { numero, fase ->
            assertEquals(LINHAS, fase.mapa.size)
            assertTrue(fase.mapa.all { it.length == COLUNAS })
            val jogo = Jogo().apply { abrirFase(numero) }
            val esperados = listOf(
                setOf(Especie.PIRANHA),
                setOf(Especie.ONCA, Especie.ANACONDA),
                setOf(Especie.PIRANHA, Especie.JACARE, Especie.ANACONDA),
                setOf(Especie.ONCA, Especie.PIRANHA, Especie.ANACONDA, Especie.JACARE),
            )
            assertEquals(esperados[numero], jogo.predadores.map { it.especie }.toSet())
            val vistas = mutableSetOf(jogo.capivara.casa)
            val fila = ArrayDeque(vistas)
            while (fila.isNotEmpty()) {
                val casa = fila.removeFirst()
                val vizinhas = direcoes.map { Casa(casa.x + it.dx, casa.y + it.dy) }.filter { fase.mapa[it.y][it.x] != '#' }
                assertTrue("beco na fase ${numero + 1}: $casa", vizinhas.size > 1)
                fila += vizinhas.filter(vistas::add)
            }
            assertTrue(vistas.containsAll(jogo.laranjas))
        }
    }

    @Test
    fun `pausado nada se mexe`() {
        val jogo = Jogo(Random(1))
        jogo.virar(Direcao.ESQUERDA)
        jogo.atualizar(0.1f)
        jogo.pausar()
        val antes = jogo.predadores.map { it.x to it.y }
        jogo.atualizar(60f)
        assertEquals(antes, jogo.predadores.map { it.x to it.y })
        assertEquals(3, jogo.vidas)
    }

    @Test
    fun `partida salva volta com fase, pontos, vidas e laranjas`() {
        val jogo = Jogo(Random(1)).apply { abrirFase(2) }
        jogo.virar(Direcao.ESQUERDA)
        repeat(30) { jogo.atualizar(1f / 60) }
        val volta = Jogo().apply { restaurar(jogo.salvar()) }
        assertTrue(jogo.pontos > 0)
        assertEquals(listOf(jogo.fase, jogo.pontos, jogo.vidas, jogo.tempo, jogo.laranjas), listOf(volta.fase, volta.pontos, volta.vidas, volta.tempo, volta.laranjas))
        assertEquals(Estado.PRONTO, volta.estado)
    }

    @Test
    fun `passar de fase comemora, recarrega as vidas e sobrevive a um app fechado`() {
        val jogo = Jogo(Random(1))
        for (numero in FASES.indices) {
            assertEquals(numero, jogo.fase)
            assertEquals(3, jogo.vidas)
            jogo.virar(Direcao.ESQUERDA)
            jogo.laranjas.clear()
            jogo.atualizar(0.01f)
            if (numero == FASES.lastIndex) break
            assertEquals(Estado.PASSOU, jogo.estado)
            assertTrue(Som.PASSOU in jogo.sons)
            val volta = Jogo().apply { restaurar(jogo.salvar()) }
            assertEquals(numero + 1, volta.fase)
            assertTrue(volta.laranjas.size > 90)
            repeat(12) { jogo.atualizar(0.2f) }
        }
        assertEquals(Estado.VENCEU, jogo.estado)
        assertTrue(Som.TROFEU in jogo.sons)
        jogo.virar(Direcao.CIMA) // um dedo na tela não pode apagar a festa
        assertEquals(Estado.VENCEU, jogo.estado)
        assertEquals("", jogo.salvar())
    }

    @Test
    fun `ser pega custa uma vida e o jogo volta ao inicio da fase`() {
        val jogo = Jogo(Random(3))
        jogo.virar(Direcao.ESQUERDA)
        while (jogo.estado == Estado.JOGANDO) jogo.atualizar(1f / 60)
        assertEquals(Estado.PEGO, jogo.estado)
        assertEquals(2, jogo.vidas)
        assertTrue(Som.PEGO in jogo.sons)
        repeat(10) { jogo.atualizar(0.2f) }
        assertEquals(Estado.PRONTO, jogo.estado)
    }

    @Test
    fun `peixinho pula na lagoa com barulho na saida e na volta`() {
        val jogo = Jogo(Random(5))
        jogo.virar(Direcao.ESQUERDA)
        var mergulhos = 0
        repeat(150) {
            jogo.atualizar(1f / 60)
            mergulhos += jogo.sons.count { it == Som.AGUA }
            jogo.sons.clear()
        }
        assertEquals(2, mergulhos)
    }

    @Test
    fun `todo som e toda musica tocam sem estourar`() {
        val gravacoes = Som.entries.map { gravarSom(it.notas) } + MUSICAS.map(::gravarMusica)
        assertEquals(FASES.size, MUSICAS.size)
        for (g in gravacoes) {
            val pico = g.maxOf { abs(it.toInt()) }
            assertTrue("pico $pico", pico in 2000..30000)
        }
        assertEquals(440f, frequencia("A4"), 0.01f)
        assertEquals(261.63f, frequencia("C4"), 0.01f)
    }

    @Test
    fun `placar ordena, limita e volta igual do texto`() {
        var recordes = emptyList<Recorde>()
        for (i in 1..12) recordes = recordes.com(novoRecorde("Ana Paula $i\n", i * 100, segundos = 90, zerou = false))
        recordes = recordes.com(novoRecorde("   ", 5000, segundos = 200, zerou = true))
        recordes = recordes.com(novoRecorde("Rápida", 5000, segundos = 150, zerou = true))
        assertEquals(10, recordes.size)
        assertEquals(Recorde("Rápida", 5000, 150, true), recordes[0]) // empate em pontos: ganha quem foi mais rápido
        assertEquals(Recorde("Capivara", 5000, 200, true), recordes[1])
        assertEquals("Ana Paula 12", recordes[2].nome)
        assertEquals(recordes, lerRecordes(recordes.paraTexto()))
        assertEquals(emptyList<Recorde>(), lerRecordes("5240 Ricardo")) // formato antigo não derruba o app
        assertEquals("2:05", relogio(125))
    }

    @Test
    fun `coracao aparece uma vez no ultimo quarto das laranjas e da uma vida`() {
        val jogo = Jogo(Random(1))
        jogo.virar(Direcao.ESQUERDA)
        val total = jogo.laranjas.size
        jogo.atualizar(0.02f)
        assertEquals(null, jogo.coracao)
        jogo.laranjas -= jogo.laranjas.take(total * 3 / 4).toSet()
        jogo.atualizar(0.02f)
        val casa = jogo.coracao!!.casa
        jogo.capivara.x = casa.x.toFloat()
        jogo.capivara.y = casa.y.toFloat()
        jogo.capivara.direcao = Direcao.PARADO
        jogo.atualizar(0.02f)
        assertEquals(4, jogo.vidas)
        assertTrue(Som.VIDA in jogo.sons)
        jogo.atualizar(0.02f)
        assertEquals(null, jogo.coracao)
        // a vida extra continua na fase seguinte
        jogo.laranjas.clear()
        jogo.atualizar(0.02f)
        assertEquals(4, Jogo().apply { restaurar(jogo.salvar()) }.vidas)
    }

    @Test
    fun `guloseima aparece, da pontos e some sozinha`() {
        var comidas = 0
        var sumiram = 0
        for (semente in 1..40) {
            val jogo = Jogo(Random(semente))
            jogo.virar(Direcao.ESQUERDA)
            var antes: Surpresa? = null
            while (jogo.estado == Estado.JOGANDO && jogo.tempo < 14f) {
                jogo.atualizar(1f / 60)
                val agora = jogo.guloseima
                if (antes == null && agora != null && semente % 2 == 0) {
                    jogo.capivara.x = agora.casa.x.toFloat()
                    jogo.capivara.y = agora.casa.y.toFloat()
                    jogo.capivara.direcao = Direcao.PARADO
                    val pontos = jogo.pontos
                    jogo.atualizar(0.001f)
                    if (Som.GULOSEIMA in jogo.sons) {
                        comidas++
                        assertTrue(jogo.pontos >= pontos + agora.pontos)
                    }
                    break
                }
                if (antes != null && agora == null && jogo.estado == Estado.JOGANDO) sumiram++
                antes = agora
            }
        }
        assertTrue("comidas $comidas, sumiram $sumiram", comidas > 0 && sumiram > 0)
        assertTrue(Guloseima.entries.all { it.sprite in SPRITES })
    }

    @Test
    fun `partida ou placar estragado nao derruba o app`() {
        for (texto in listOf("", "lixo", "9;0;3;0.0;false;", "0;1;3;0.0;false;1,1 1", "0;x;3;0.0;false;1,1", "0;1;3;0.0;false;1,1\r\n")) {
            val jogo = Jogo().apply { restaurar(texto) }
            assertEquals(texto, listOf(0, 0, 3, true), listOf(jogo.fase, jogo.pontos, jogo.vidas, jogo.laranjas.size > 50))
        }
        assertEquals(emptyList<Recorde>(), lerRecordes("x;1;true;Ana\n;;;\n"))
    }

    @Test
    fun `os dez idiomas tem todos os textos e cabem nos botoes`() {
        val texto = Regex("""<string name="(\w+)">(.*)</string>""")
        val idiomas = File("src/main/res").listFiles()!!.map { File(it, "strings.xml") }.filter { it.exists() }
            .associate { arquivo -> arquivo.parentFile!!.name to texto.findAll(arquivo.readText()).associate { it.groupValues[1] to it.groupValues[2] } }
        assertEquals(10, idiomas.size)
        val chaves = idiomas.getValue("values").keys
        for ((idioma, textos) in idiomas) {
            assertEquals(idioma, chaves, textos.keys)
            assertTrue(idioma, "%1\$d" in textos.getValue("fase"))
            for (chave in listOf("sair", "salvar", "pular", "fechar", "ficar")) {
                assertTrue("$idioma $chave", textos.getValue(chave).length <= 10)
            }
        }
    }

    @Test
    fun `partidas aleatorias nao atravessam parede e o choque elimina predadores`() {
        val sorte = Random(42)
        var choques = 0
        var eliminados = 0
        var voltaram = 0
        repeat(400) { partida ->
            val jogo = Jogo(sorte).apply { abrirFase(partida % FASES.size) }
            repeat(4000) {
                if (sorte.nextInt(10) == 0) jogo.virar(Direcao.entries.drop(1).random(sorte))
                val vidas = jogo.vidas
                val bichos = jogo.predadores
                val sumidos = bichos.map { it.sumido > 0f }
                val tinhaChoque = jogo.choque > 0f
                jogo.atualizar(sorte.nextFloat() * 0.05f)
                if (!tinhaChoque && jogo.choque > 0f) choques++
                if (bichos === jogo.predadores) bichos.forEachIndexed { i, b ->
                    if (!sumidos[i] && b.sumido > 0f) {
                        eliminados++
                        assertEquals(vidas, jogo.vidas)
                    }
                    if (sumidos[i] && b.sumido <= 0f) voltaram++
                }
                for (bicho in jogo.predadores + jogo.capivara) {
                    assertTrue(FASES[jogo.fase].mapa[bicho.casa.y][bicho.casa.x] != '#')
                    val foraDoCentro = minOf(abs(bicho.x - bicho.casa.x), abs(bicho.y - bicho.casa.y))
                    assertTrue(foraDoCentro < 0.001f)
                }
            }
        }
        println("choques $choques, eliminados $eliminados, voltaram $voltaram")
        assertTrue(choques > 0 && eliminados > 0 && voltaram > 0)
    }
}
