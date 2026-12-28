package com.dopromptaoplay.pacvara

/** Os mesmos sons do HTML. */
// onda, início, duração, frequência inicial, frequência final, volume
enum class Som(val notas: List<String>) {
    LARANJA(listOf(
        "seno 0 0.06 420 900 0.4",
        "seno 0.05 0.07 650 1300 0.35",
    )),
    PEIXE(listOf(
        "seno 0 0.12 500 120 0.5",
        "quadrada 0.1 0.3 200 1800 0.18",
        "ruido 0.1 0.3 6000 1500 0.35",
    )),
    CHOQUE(listOf(
        "quadrada 0 0.6 110 110 0.1",
        "ruido 0.02 0.05 7000 4000 0.35",
        "quadrada 0.1 0.08 1500 300 0.12",
        "ruido 0.18 0.04 8000 5000 0.3",
        "ruido 0.3 0.09 6000 2500 0.35",
        "quadrada 0.32 0.06 2200 500 0.12",
        "ruido 0.46 0.05 8000 4000 0.3",
    )),
    AGUA(listOf(
        "ruido 0 0.22 3500 500 0.7",
        "seno 0.03 0.08 350 900 0.25",
        "seno 0.12 0.06 600 1300 0.18",
    )),
    ZAP(listOf(
        "quadrada 0 0.25 1600 90 0.25",
        "ruido 0 0.15 7000 2000 0.4",
        "seno 0.22 0.12 200 700 0.4",
    )),
    PEGO(listOf(
        "trompete 0 0.28 466 440 0.4",
        "trompete 0.3 0.28 440 415 0.4",
        "trompete 0.6 0.28 415 392 0.4",
        "trompete 0.9 0.2 392 360 0.45",
        "trompete 1 0.2 375 335 0.4",
        "trompete 1.1 0.25 350 300 0.4",
        "trompete 1.22 0.45 320 200 0.35",
    )),
    PASSOU(listOf(
        "seno 0 0.3 300 1400 0.35",
        "triangulo 0.3 0.14 523 523 0.4",
        "triangulo 0.42 0.14 659 659 0.4",
        "triangulo 0.54 0.14 784 784 0.4",
        "triangulo 0.66 0.3 1047 1047 0.45",
        "seno 1 0.1 700 250 0.4",
        "seno 1.1 0.25 250 900 0.4",
        "trompete 1.4 0.35 1047 1047 0.3",
    )),
    TROFEU(listOf(
        "trompete 0 0.18 523 523 0.3",
        "trompete 0.15 0.18 523 523 0.3",
        "trompete 0.3 0.18 523 523 0.3",
        "trompete 0.45 0.5 659 659 0.3",
        "trompete 0.9 0.3 587 587 0.3",
        "trompete 1.15 0.3 659 659 0.3",
        "trompete 1.4 1.4 784 784 0.32",
        "trompete 1.4 1.4 523 523 0.22",
        "triangulo 1.6 0.2 1568 1568 0.2",
        "triangulo 1.8 0.2 2093 2093 0.2",
        "triangulo 2 0.8 2637 2637 0.15",
    )),
    GULOSEIMA(listOf(
        "seno 0 0.09 500 300 0.4",
        "ruido 0 0.06 4000 1500 0.3",
        "triangulo 0.08 0.1 784 784 0.4",
        "triangulo 0.16 0.22 1175 1175 0.4",
    )),
    VIDA(listOf(
        "triangulo 0 0.12 523 523 0.4",
        "triangulo 0.1 0.12 784 784 0.4",
        "triangulo 0.2 0.12 1047 1047 0.4",
        "triangulo 0.3 0.4 1568 1568 0.4",
    )),
}

class Musica(val bpm: Int, val vozes: List<String>)

// voz: onda, volume, duração de cada nota, e depois as notas. O ponto é silêncio
val MUSICAS = listOf(
    Musica(92, listOf(
        "seno 0.10 1.9 E5 . G5 . A5 . G5 . E5 . D5 . C5 . . . D5 . E5 . G5 . E5 . D5 . . . . . . . E5 . G5 . A5 . C6 . A5 . G5 . E5 . . . D5 . E5 . D5 . A4 . C5 . . . . . . .",
        "triangulo 0.09 2 C3 . G3 . C3 . G3 . A2 . E3 . A2 . E3 . F3 . C4 . F3 . C4 . G2 . D3 . G2 . D3 . C3 . G3 . C3 . G3 . A2 . E3 . A2 . E3 . G2 . D3 . G2 . D3 . C3 . G3 . C3 . G3 .",
    )),
    Musica(112, listOf(
        "triangulo 0.10 1.4 D5 . F#5 A5 . B5 A5 . F#5 . E5 D5 . E5 F#5 . G5 . B5 A5 . G5 F#5 . E5 . . . . . . . D5 . F#5 A5 . C6 B5 . A5 . G5 F#5 . E5 D5 . C5 . E5 G5 . F#5 E5 . D5 . . . . . . .",
        "triangulo 0.10 1.6 D3 . . D3 . . A2 . D3 . . D3 . . A2 . G2 . . G2 . . D3 . A2 . . A2 . . E3 . D3 . . D3 . . A2 . D3 . . D3 . . A2 . C3 . . C3 . . G2 . D3 . . D3 . . A2 .",
        "ruido 0.05 0.3 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8 . . C8 . . . C8 C8",
    )),
    Musica(80, listOf(
        "seno 0.10 1.7 D4 . . F4 . . E4 . D4 . . . . . A3 . D4 . . F4 . . G#4 . A4 . . . . . . . G#4 . . F4 . . D4 . F4 . . . . . E4 . D4 . . C4 . . A3 . D4 . . . . . . .",
        "triangulo 0.09 2 D3 . . . A3 . . . D3 . . . A3 . . . A#2 . . . F3 . . . A2 . . . E3 . . . A#2 . . . F3 . . . D3 . . . A3 . . . A2 . . . E3 . . . D3 . . . A3 . . .",
        "seno 0.04 0.4 . . . . . . . . . . . D6 . D6 . . . . . . . . . . . . . D6 . D6 . . . . . . . . . . . . . D6 . D6 . . . . . . . . . . . . . D6 . D6 . .",
    )),
    Musica(88, listOf(
        "seno 0.10 1.8 A4 . C5 . E5 . . . D5 . C5 . B4 . . . C5 . E5 . A5 . . . G5 . E5 . . . . . F5 . E5 . D5 . . . E5 . D5 . C5 . . . B4 . C5 . D5 . B4 . A4 . . . . . . .",
        "triangulo 0.09 2.2 A2 . . . E3 . . . E3 . . . B2 . . . A2 . . . E3 . . . C3 . . . G3 . . . F3 . . . C4 . . . C3 . . . G3 . . . E3 . . . B2 . . . A2 . . . E3 . . .",
        "seno 0.02 0.25 . . . . B7 B7 B7 . . . . . . . . . . . . . B7 B7 B7 . . . . . . . . . . . . . B7 B7 B7 . . . . . . . . . . . . . B7 B7 B7 . . . . . . . . .",
    )),
)
