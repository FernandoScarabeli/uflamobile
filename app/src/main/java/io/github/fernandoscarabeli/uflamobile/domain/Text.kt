package io.github.fernandoscarabeli.uflamobile.domain

import java.text.Normalizer

private val ACCENTS = Regex("\\p{Mn}+")
private val NOT_ALPHANUMERIC = Regex("[^a-z0-9]+")
private val SUBJECT_CODE = Regex("(?<![A-Z])[A-Z]{3}\\d{3}(?!\\d)")

/** Palavras em minúsculas e sem acento, pra comparar textos digitados de jeitos diferentes. */
fun String.normalizedWords(): List<String> = Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace(ACCENTS, "")
    .lowercase()
    .split(NOT_ALPHANUMERIC)
    .filter { it.isNotEmpty() }

/** "2026/2 - GCC129 - Sistemas Distribuídos" tem o código "GCC129". */
fun findSubjectCode(text: String): String? = SUBJECT_CODE.find(text)?.value
