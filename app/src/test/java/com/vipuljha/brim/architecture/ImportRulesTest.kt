package com.vipuljha.brim.architecture

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ImportRulesTest {
    private val noAndroidInModel = LayerRule("app.model", listOf("android", "androidx"))
    private val featureOnlyUsesDomain = LayerRule("app.feature", listOf("app.data"))

    @Test
    fun parse_readsPackageAndImports_includingAliases() {
        val file = ImportRules.parse(
            path = "Foo.kt",
            text = """
                package app.model.water

                import java.time.Instant
                import android.content.Context as Ctx

                class Foo
            """.trimIndent()
        )

        assertThat(file.packageName).isEqualTo("app.model.water")
        assertThat(file.imports).containsExactly("java.time.Instant", "android.content.Context")
    }

    @Test
    fun forbiddenImportInsideLayer_isReported() {
        val file = SourceFile("Volume.kt", "app.model", listOf("android.content.Context"))

        val violations = ImportRules.violations(listOf(file), listOf(noAndroidInModel))

        assertThat(violations).containsExactly(Violation("Volume.kt", "android.content.Context", "app.model"))
    }

    @Test
    fun subpackagesBelongToTheirLayer() {
        val file = SourceFile("HomeScreen.kt", "app.feature.home", listOf("app.data.database.Dao"))

        val violations = ImportRules.violations(listOf(file), listOf(featureOnlyUsesDomain))

        assertThat(violations).hasSize(1)
    }

    @Test
    fun allowedImports_areNotReported() {
        val file =
            SourceFile(
                "HomeScreen.kt",
                "app.feature.home",
                listOf("app.domain.LogIntake", "kotlinx.coroutines.flow.Flow")
            )

        assertThat(ImportRules.violations(listOf(file), listOf(featureOnlyUsesDomain))).isEmpty()
    }

    @Test
    fun prefixMatchesWholePackageSegmentsOnly() {
        val androidOnly = LayerRule("app.model", listOf("android"))
        val file = SourceFile("Volume.kt", "app.model", listOf("androidx.annotation.Keep"))
        val lookalikeLayer = SourceFile("X.kt", "app.modelling", listOf("android.os.Build"))

        assertThat(ImportRules.violations(listOf(file, lookalikeLayer), listOf(androidOnly))).isEmpty()
    }
}
