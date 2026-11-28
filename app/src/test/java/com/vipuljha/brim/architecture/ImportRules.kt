package com.vipuljha.brim.architecture

data class SourceFile(val path: String, val packageName: String, val imports: List<String>)

data class LayerRule(val layer: String, val forbidden: List<String>)

data class Violation(val path: String, val import: String, val layer: String)

object ImportRules {
    private val packageLine = Regex("""^\s*package\s+([\w.]+)""", RegexOption.MULTILINE)
    private val importLine = Regex("""^\s*import\s+([\w.]+)""", RegexOption.MULTILINE)

    fun parse(path: String, text: String) = SourceFile(
        path = path,
        packageName = packageLine.find(text)?.groupValues?.get(1).orEmpty(),
        imports = importLine.findAll(text).map { it.groupValues[1] }.toList()
    )

    fun violations(files: List<SourceFile>, rules: List<LayerRule>): List<Violation> = files.flatMap { file ->
        rules.filter { file.packageName.isWithin(it.layer) }.flatMap { rule ->
            file.imports
                .filter { import -> rule.forbidden.any { import.isWithin(it) } }
                .map { Violation(file.path, it, rule.layer) }
        }
    }

    private fun String.isWithin(prefix: String) = this == prefix || startsWith("$prefix.")
}
