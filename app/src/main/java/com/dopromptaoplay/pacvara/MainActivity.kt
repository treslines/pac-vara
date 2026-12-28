package com.dopromptaoplay.pacvara

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

/** Mantém a partida viva quando a tela gira e guarda uma cópia em SharedPreferences. */
class JogoViewModel(app: Application) : AndroidViewModel(app) {
    private val memoria = app.getSharedPreferences("pacvara", Context.MODE_PRIVATE)
    private val caixaDeSom = CaixaDeSom(viewModelScope)
    val avaliacao = Avaliacao(app)
    val jogo = Jogo().apply { memoria.getString("partida", null)?.let(::restaurar) }

    var recordes by mutableStateOf(lerRecordes(memoria.getString("recordes", "")!!))
        private set

    /** Quem acabou de entrar no placar, para aparecer destacado. */
    var recordeNovo by mutableStateOf<Recorde?>(null)
        private set
    var comSom by mutableStateOf(memoria.getBoolean("som", true))
        private set

    fun avancar(segundos: Float) {
        val antes = jogo.estado
        jogo.atualizar(segundos)
        val terminouFase = jogo.estado == Estado.PASSOU || jogo.estado == Estado.VENCEU
        if (terminouFase && jogo.estado != antes) avaliacao.preparar()
        if (jogo.estado == Estado.JOGANDO) avaliacao.esquecer()
        caixaDeSom.acompanhar(jogo, comSom)
    }

    fun trocarSom() {
        comSom = !comSom
        memoria.edit { putBoolean("som", comSom) }
    }

    fun guardarRecorde(nome: String) {
        val novo = novoRecorde(nome, jogo.pontos, jogo.tempo.toInt(), zerou = jogo.estado == Estado.VENCEU)
        recordes = recordes.com(novo)
        recordeNovo = novo
        memoria.edit { putString("recordes", recordes.paraTexto()) }
        jogo.novoJogo()
    }

    fun sairDaTela() {
        jogo.pausar()
        caixaDeSom.pausar()
        memoria.edit { putString("partida", jogo.salvar()) }
    }

    override fun onCleared() = caixaDeSom.soltar()
}

class MainActivity : ComponentActivity() {
    private val modelo: JogoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barra = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barra, barra)
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            TelaDoJogo(
                modelo = modelo,
                aoAvaliar = { modelo.avaliacao.mostrar(this) },
                aoSair = {
                    modelo.jogo.novoJogo()
                    finish()
                },
            )
        }
    }

    /** O Android avisa que o app saiu da tela: pausa, silencia e salva. */
    override fun onPause() {
        super.onPause()
        modelo.sairDaTela()
    }
}
