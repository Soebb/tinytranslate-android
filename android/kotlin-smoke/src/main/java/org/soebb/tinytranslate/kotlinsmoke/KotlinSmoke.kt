package org.soebb.tinytranslate.kotlinsmoke

import org.soebb.tinytranslate.ModelManager
import org.soebb.tinytranslate.TranslationOptions

/** Compile-time Kotlin consumer example. Call on a worker thread. */
object KotlinSmoke {
    fun translate(models: ModelManager, input: String): String {
        models.download("en", "fa", null)
        return models.open("en", "fa").use { translator ->
            translator.setThreads(2)
            val options = TranslationOptions.Builder().beamSize(2).build()
            translator.translate(input, options)
        }
    }

    fun stream(models: ModelManager, input: String): String {
        return models.open("en", "fa").use { translator ->
            translator.stream(input, TranslationOptions.DEFAULT).use { stream ->
                var result = ""
                while (true) {
                    val next = stream.next() ?: break
                    result = next
                }
                result
            }
        }
    }
}
