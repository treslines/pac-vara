package com.dopromptaoplay.capiman

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * A janela de estrelas da Play Store, dentro do app.
 *
 * Quem decide se ela aparece é o Google: existe um limite por pessoa, e ele não conta se apareceu ou não.
 * Por isso o jogo nunca espera por ela. Se der errado, a partida segue como se nada tivesse acontecido.
 */
class Avaliacao(contexto: Context) {
    private val play = ReviewManagerFactory.create(contexto)
    private var convite by mutableStateOf<ReviewInfo?>(null)
    val pronta get() = convite != null

    /** Pede o convite antes, porque a resposta demora um pouco. */
    fun preparar() {
        play.requestReviewFlow().addOnCompleteListener {
            convite = if (it.isSuccessful) it.result else null
            Log.d("Capiman", "avaliação: " + if (it.isSuccessful) "convite pronto" else "sem convite, ${it.exception?.message}")
        }
    }

    fun mostrar(tela: Activity) {
        val atual = convite ?: return
        convite = null
        play.launchReviewFlow(tela, atual).addOnCompleteListener { Log.d("Capiman", "avaliação: terminou") }
    }

    /** A pessoa já voltou a jogar: não atrapalha. */
    fun esquecer() {
        convite = null
    }
}
