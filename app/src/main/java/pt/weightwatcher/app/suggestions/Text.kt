package pt.weightwatcher.app.suggestions

import java.text.Normalizer

/** minúsculas, sem acentos, para comparar nomes de alimentos. */
fun String.normalized(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").trim()
