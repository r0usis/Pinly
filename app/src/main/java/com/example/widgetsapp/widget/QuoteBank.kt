package com.example.widgetsapp.widget

import java.time.Instant
import java.time.ZoneId

object QuoteBank {
    val quotes = listOf(
        "Tudo vale a pena se a alma não é pequena." to "Fernando Pessoa",
        "Navegar é preciso; viver não é preciso." to "Fernando Pessoa",
        "Para ser grande, sê inteiro: nada teu exagera ou exclui." to "Ricardo Reis",
        "O essencial é invisível aos olhos." to "Antoine de Saint-Exupéry",
        "Só sei que nada sei." to "Sócrates",
        "Penso, logo existo." to "René Descartes",
        "No meio do caminho tinha uma pedra." to "Carlos Drummond de Andrade",
        "Que seja infinito enquanto dure." to "Vinicius de Moraes",
        "A gente não faz amigos, reconhece-os." to "Vinicius de Moraes",
        "Feliz aquele que transfere o que sabe e aprende o que ensina." to "Cora Coralina",
        "Ninguém educa ninguém; os homens se educam entre si, mediatizados pelo mundo." to "Paulo Freire",
        "A imaginação é mais importante que o conhecimento." to "Albert Einstein",
        "Há mais coisas entre o céu e a terra do que sonha a nossa filosofia." to "William Shakespeare",
        "A palavra é metade de quem a pronuncia e metade de quem a escuta." to "Michel de Montaigne",
        "Tudo o que temos de decidir é o que fazer com o tempo que nos é dado." to "J. R. R. Tolkien",
        "Cada um sabe a dor e a delícia de ser o que é." to "Caetano Veloso",
        "Quem sabe faz a hora, não espera acontecer." to "Geraldo Vandré",
        "Nada se cria, tudo se transforma." to "Antoine Lavoisier",
        "Viver é a coisa mais rara do mundo. A maioria das pessoas apenas existe." to "Oscar Wilde",
        "O homem é a medida de todas as coisas." to "Protágoras",
    )

    /** A mesma citação o dia inteiro; troca à meia-noite. */
    fun today(nowMillis: Long): Pair<String, String> {
        val day = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        return quotes[(day % quotes.size).toInt()]
    }
}
