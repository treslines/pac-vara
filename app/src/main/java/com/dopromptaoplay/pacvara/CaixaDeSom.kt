package com.dopromptaoplay.pacvara

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Toca os efeitos e a música de cada fase. */
class CaixaDeSom(escopo: CoroutineScope) {
    private val faixas = ConcurrentHashMap<Any, AudioTrack>()

    init {
        // grava tudo fora da tela, para o jogo abrir sem esperar
        escopo.launch(Dispatchers.Default) {
            for (som in Som.entries) {
                ensureActive()
                criarFaixa(gravarSom(som.notas), repetir = som == Som.CHOQUE)?.let { faixas[som] = it }
            }
            MUSICAS.forEachIndexed { fase, musica ->
                ensureActive()
                criarFaixa(gravarMusica(musica), repetir = true)?.let { faixas[fase] = it }
            }
        }
    }

    /** Chamada a cada quadro: toca o que aconteceu e liga ou pausa o que fica repetindo. */
    fun acompanhar(jogo: Jogo, ligado: Boolean) {
        if (ligado) jogo.sons.distinct().forEach(::tocar)
        jogo.sons.clear()
        val jogando = ligado && jogo.estado == Estado.JOGANDO
        MUSICAS.indices.forEach { manter(it, jogando && it == jogo.fase) }
        manter(Som.CHOQUE, jogando && jogo.choque > 0f)
    }

    fun pausar() = faixas.keys.forEach { manter(it, false) }

    fun soltar() {
        faixas.values.forEach { it.release() }
        faixas.clear()
    }

    private fun tocar(som: Som) {
        val faixa = faixas[som] ?: return
        faixa.stop()
        faixa.reloadStaticData() // volta para o começo
        faixa.play()
    }

    private fun manter(chave: Any, deveTocar: Boolean) {
        val faixa = faixas[chave] ?: return
        val tocando = faixa.playState == AudioTrack.PLAYSTATE_PLAYING
        if (deveTocar && !tocando) faixa.play() else if (!deveTocar && tocando) faixa.pause()
    }

    /** Sem saída de áudio o jogo continua, só fica mudo. */
    private fun criarFaixa(pcm: ShortArray, repetir: Boolean): AudioTrack? = runCatching {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(TAXA)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
            .apply {
                write(pcm, 0, pcm.size)
                if (repetir) setLoopPoints(0, pcm.size, -1)
            }
    }.getOrNull()
}
