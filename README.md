# Capiman

Um jogo de labirinto feito com IA em HTML e refeito em Jetpack Compose, sem biblioteca de jogos.
Quatro fases com cenário e música próprios, uma capivara, quatro predadores, um peixe elétrico, guloseimas, vida extra e dez idiomas. Projeto do canal **Do Prompt ao Play**.

No Youtube vídeo o jogo se chama **Pac-Vara**. Para a Play Store ele ganhou o nome **Capiman**; o código é o mesmo.

## Como rodar
1. Abra esta pasta no Android Studio.
2. Espere o projeto sincronizar e aperte o play.

## Onde está cada coisa
| Arquivo | O que tem |
|---|---|
| `Fases.kt` | Os quatro mapas e os enfeites, em texto. |
| `Sprites.kt` | Os desenhos, em texto. Cada letra é uma cor. |
| `Sons.kt` | Os efeitos e as músicas, em texto. Nenhum arquivo de áudio. |
| `Jogo.kt` | As regras, em Kotlin puro: movimento, predadores, choque, guloseimas, vida extra, pontos, tempo e vidas. |
| `TelaDoJogo.kt` | A tela, o controle pelo dedo, o relógio, os avisos e as janelas. |
| `Componentes.kt` | As peças da interface: letra, ícone, painel, botões e campo do nome. |
| `Desenho.kt` | Tudo que é pintado: labirinto, bichos, cenário, troféu e confete. |
| `Sintetizador.kt` e `CaixaDeSom.kt` | Transformam as notas em som e tocam. |
| `Recordes.kt` | O placar: nome, pontos, tempo e quem zerou. |
| `Avaliacao.kt` | Pede a avaliação da Play Store no fim de cada fase. |
| `res/values-*` | As traduções. |
| `MainActivity.kt` | Abre a tela, pausa e salva a partida. |
| `JogoTest.kt` | Os testes: velocidade igual em 60, 90 e 120 Hz, mapas sem beco, pausa, partida salva, choque, guloseimas, vida extra, sons, placar e traduções. |

Rodar os testes: `./gradlew testDebugUnitTest`

## Avaliação dentro do app
Usa a biblioteca oficial `com.google.android.play:review`. No fim de cada fase o jogo pede a janela de estrelas, mas quem decide se ela aparece é o Google.
Rodando pelo Android Studio ela não aparece. Para ver de verdade:
1. Publique o app na faixa de **teste interno** do Play Console e coloque a sua conta como testadora.
2. No celular, deixe essa conta como a principal da Play Store e instale o app por lá.
3. Termine uma fase. Se você já avaliou o app, apague a avaliação antes.

No teste interno não existe limite de vezes. O que acontece aparece no Logcat, com o filtro `Capiman`.

## Letras
Baloo 2 e, em russo, Nunito, reduzidas para caber no app. As duas são livres (SIL Open Font License); as licenças estão em `assets/licencas`.

## Faça o seu
Troque os mapas, os bichos e as cores. Não use personagens de jogos que já existem.

## Licença
MIT: pode usar, mudar e publicar a sua versão, mantendo o arquivo `LICENSE`. As letras têm licença própria (SIL Open Font License), em `app/src/main/assets/licencas`.
