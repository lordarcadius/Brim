package com.vipuljha.brim.architecture

import com.google.common.truth.Truth.assertWithMessage
import java.io.File
import org.junit.Test

class LayerRulesTest {
    private val app = "com.vipuljha.brim"

    private val rules = listOf(
        LayerRule("$app.model", listOf("android", "androidx")),
        LayerRule("$app.domain", listOf("android", "androidx")),
        LayerRule("$app.feature", listOf("$app.data", "$app.reminders")),
        LayerRule("$app.designsystem", listOf("$app.feature", "$app.data", "$app.domain", "$app.reminders"))
    )

    @Test
    fun productionCodeRespectsLayerRules() {
        val sources = listOf("src/main/java", "src/debug/java", "src/release/java")
            .map(::File)
            .filter(File::isDirectory)
            .flatMap { root -> root.walkTopDown().filter { it.extension == "kt" }.toList() }
            .map { ImportRules.parse(it.path, it.readText()) }

        assertWithMessage("no Kotlin sources found; is the working directory the app module?")
            .that(sources).isNotEmpty()
        assertWithMessage("layer rule violations")
            .that(ImportRules.violations(sources, rules)).isEmpty()
    }
}
