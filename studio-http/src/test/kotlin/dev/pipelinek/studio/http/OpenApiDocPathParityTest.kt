package dev.pipelinek.studio.http

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Parity between the served route set, the runtime document
 * (`OpenApiDoc.current`, served at `GET /openapi.json`), and the curated
 * `contracts/openapi.yaml`. The served document presents as the contract,
 * so the three must agree exactly, paths and verbs:
 *
 * - Served routes (`StudioHttpModule` plus the sibling route files its
 *   install calls name) must equal the public document paths: not
 *   `x-internal`, not deprecated. Adding a served route without
 *   documenting it fails this test, as does documenting a public path
 *   no installed route file wires.
 * - Route families in sibling files whose installer `StudioHttpModule`
 *   does not call in this build must equal the document paths marked
 *   `x-internal: true`. They remain in the document so the document
 *   covers the full route-file set, flagged so SDK generators skip them.
 * - Deprecated document paths must not be wired by any route file.
 * - Both documents must declare the same path set.
 *
 * The partitions are derived from the document flags themselves
 * (`x-internal`, `deprecated`), not from a test-side exception list:
 * reclassifying a family means editing the document flags, and this
 * test then holds the family to the matching route set.
 *
 * The YAML side is read with a regex over the raw text instead of a YAML
 * parser to avoid pulling in a parser dependency for what is
 * structurally a flat list of `  /path:` lines. The Kotlin side is
 * scanned with a brace-aware tokenizer: nested
 * `route("/prefix") { get("/inner") }` declarations compose to the
 * contract path, and braces inside string literals (path parameters
 * such as `{runId}`) never perturb the nesting depth.
 */
class OpenApiDocPathParityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `contracts openapi yaml and OpenApiDoc share the same path set`() {
        val yamlPaths = extractYamlTopLevelPaths(resolveContractsFile().readText())
        val docPaths = docPathsObject().keys

        assertEquals(
            emptySet(), yamlPaths - docPaths,
            "openapi.yaml declares paths that OpenApiDoc.kt does not",
        )
        assertEquals(
            emptySet(), docPaths - yamlPaths,
            "OpenApiDoc.kt declares paths that openapi.yaml does not",
        )
        assertTrue(yamlPaths.isNotEmpty(), "openapi.yaml path set must be non-empty")
    }

    @Test
    fun `every active path declares at least one HTTP method`() {
        val deprecated = deprecatedDocPaths()
        for ((path, verbs) in docRouteMap()) {
            if (path in deprecated) continue
            assertTrue(
                verbs.isNotEmpty(),
                "path $path declares no HTTP method; OpenAPI 3.1 requires at least one of " +
                    HTTP_VERBS.joinToString(),
            )
        }
    }

    @Test
    fun `deprecated routes carry the deprecated flag in both documents`() {
        val deprecated = deprecatedDocPaths()
        assertTrue(
            deprecated.isNotEmpty(),
            "expected at least one deprecated path in OpenApiDoc.kt",
        )
        val yamlText = resolveContractsFile().readText()
        val paths = docPathsObject()
        for (path in deprecated) {
            val block = yamlPathBlock(yamlText, path)
            assertTrue(
                block.contains("deprecated: true"),
                "path $path block in openapi.yaml must declare deprecated: true, got:\n$block",
            )
            val item = paths.getValue(path) as JsonObject
            val flaggedInDoc = item.values.any { verb ->
                verb is JsonObject && verb["deprecated"] == JsonPrimitive(true)
            }
            assertTrue(
                flaggedInDoc,
                "OpenApiDoc path $path must carry deprecated: true on at least one verb",
            )
        }
    }

    @Test
    fun `served routes match the public document surface`() {
        val excluded = internalDocPaths() + deprecatedDocPaths()
        val publicDoc = docRouteMap().filterKeys { it !in excluded }
        assertEquals(
            publicDoc, servedRouteMap(),
            "served routes (StudioHttpModule + installed siblings) and the " +
                "public OpenApiDoc surface must agree on paths and verbs",
        )
    }

    @Test
    fun `uninstalled route families match the x-internal surface`() {
        val internal = internalDocPaths()
        assertTrue(
            internal.intersect(deprecatedDocPaths()).isEmpty(),
            "a path must not be both x-internal and deprecated: " +
                internal.intersect(deprecatedDocPaths()),
        )
        val internalDoc = docRouteMap().filterKeys { it in internal }
        assertEquals(
            internalDoc, uninstalledRouteMap(),
            "route families whose installer StudioHttpModule does not call " +
                "and the x-internal OpenApiDoc surface must agree on paths and verbs",
        )
    }

    @Test
    fun `internal paths are marked x-internal in openapi yaml`() {
        val yamlText = resolveContractsFile().readText()
        for (path in internalDocPaths()) {
            val block = yamlPathBlock(yamlText, path)
            assertTrue(
                block.contains("x-internal: true"),
                "path $path block in openapi.yaml must declare x-internal: true, got:\n$block",
            )
        }
    }

    @Test
    fun `deprecated paths are not wired by any route file`() {
        val declared = servedRouteMap().keys + uninstalledRouteMap().keys
        val wired = deprecatedDocPaths().intersect(declared)
        assertTrue(
            wired.isEmpty(),
            "deprecated paths must never be wired, but route files declare: $wired",
        )
    }

    /**
     * Resolve `contracts/openapi.yaml` by walking up from the test JVM's
     * working directory. Gradle sets cwd to the module directory for
     * `:studio-http:test`; this climbs until it finds the contract. If
     * the contract ever moves out of the repo root, this resolver will
     * fail loudly rather than silently misreport.
     */
    private fun resolveContractsFile(): File {
        val name = "contracts/openapi.yaml"
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, name)
            if (candidate.isFile) return candidate
            dir = dir.parentFile
        }
        error("$name not found walking up from ${System.getProperty("user.dir")}")
    }

    private fun docPathsObject(): JsonObject {
        val root = json.parseToJsonElement(OpenApiDoc.current).jsonObject
        return root["paths"] as? JsonObject
            ?: error("OpenApiDoc.current has no `paths` object")
    }

    /** Path to declared verbs, straight from the served document. */
    private fun docRouteMap(): Map<String, Set<String>> =
        docPathsObject().mapValues { (_, item) ->
            (item as JsonObject).keys.filter { it in HTTP_VERBS }.toSet()
        }

    /** Paths whose operations carry `deprecated: true`. */
    private fun deprecatedDocPaths(): Set<String> =
        docPathsObject().filter { (_, item) ->
            (item as JsonObject).values.any { verb ->
                verb is JsonObject && verb["deprecated"] == JsonPrimitive(true)
            }
        }.keys

    /** Paths whose path item carries `x-internal: true`. */
    private fun internalDocPaths(): Set<String> =
        docPathsObject().filter { (_, item) ->
            (item as JsonObject)["x-internal"] == JsonPrimitive(true)
        }.keys

    /**
     * Extract the top-level path keys from an OpenAPI 3.1 YAML document.
     * Each path is a YAML mapping key at indent 2 (2 spaces) under
     * `paths:`. The regex tolerates trailing whitespace and a `:` suffix
     * on the key line.
     */
    private fun extractYamlTopLevelPaths(yamlText: String): Set<String> {
        val blockMatch = Regex(
            """(?ms)^paths:\s*\n(.*?)(?=^\S|\z)""",
        ).find(yamlText) ?: error("openapi.yaml has no top-level `paths:` block")
        val block = blockMatch.groupValues[1]
        return Regex("""^  (/[\w{}/:_\-.]*):""", RegexOption.MULTILINE)
            .findAll(block)
            .map { it.groupValues[1] }
            .toSet()
    }

    /** The YAML block under one path key, up to the next path or `components:`. */
    private fun yamlPathBlock(yamlText: String, path: String): String =
        Regex("""(?ms)^  ${Regex.escape(path)}:\s*\n(.*?)(?=^  /|\ncomponents:|\z)""")
            .find(yamlText)?.groupValues?.get(1)
            ?: error("could not locate the $path block in openapi.yaml")

    private fun httpPackageDir(): File {
        val dir = File("src/main/kotlin/dev/pipelinek/studio/http")
        require(dir.isDirectory) {
            "studio-http source dir not found from ${System.getProperty("user.dir")}"
        }
        return dir
    }

    private fun moduleFile(): File = File(httpPackageDir(), "StudioHttpModule.kt")

    /**
     * Sibling files `StudioHttpModule` actually installs, derived from
     * its own `installXxxRoutes(...)` calls so this list cannot go stale
     * when a family is wired or unwired.
     */
    private fun installedSiblingFiles(moduleSource: String): List<File> {
        val codeOnly = moduleSource.lineSequence()
            .filter { line ->
                val trimmed = line.trim()
                !trimmed.startsWith("//") && !trimmed.startsWith("*")
            }
            .joinToString("\n")
        return Regex("""install(\w+)Routes\s*\(""").findAll(codeOnly)
            .map { File(httpPackageDir(), "${it.groupValues[1]}Routes.kt") }
            .toList()
    }

    private fun siblingRouteFiles(): List<File> =
        httpPackageDir().listFiles { file -> file.name.endsWith("Routes.kt") }
            ?.sortedBy { it.name }
            ?: error("no sibling route files under ${httpPackageDir()}")

    /** Routes served in production: the module plus its installed siblings. */
    private fun servedRouteMap(): Map<String, Set<String>> {
        val module = moduleFile()
        val installed = installedSiblingFiles(module.readText())
        for (file in installed) {
            require(file.isFile) { "StudioHttpModule installs ${file.name} but the file is missing" }
        }
        return scanFiles(listOf(module) + installed)
    }

    /** Routes declared by sibling files this build does not install. */
    private fun uninstalledRouteMap(): Map<String, Set<String>> {
        val installedNames = installedSiblingFiles(moduleFile().readText())
            .map { it.name }
            .toSet()
        val uninstalled = siblingRouteFiles().filter { it.name !in installedNames }
        return scanFiles(uninstalled)
    }

    private fun scanFiles(files: List<File>): Map<String, Set<String>> {
        val out = mutableMapOf<String, MutableSet<String>>()
        for (file in files) {
            for ((path, verbs) in scanKtorDsl(file.readText())) {
                out.getOrPut(path) { mutableSetOf() } += verbs
            }
        }
        return out
    }

    /**
     * Scan one route file for Ktor routing DSL declarations and return
     * path to verbs. `route("/prefix")` pushes a context that braces
     * scope; inner verbs compose every enclosing prefix. `sse(...)`
     * counts as `get`. A verb call only counts when its argument is a
     * single string literal closed by `)` (or the bare `get {` form),
     * so lookalike calls such as a JSON builder's `put("k", value)`
     * never register as routes. Braces inside string literals are
     * ignored, and raw-string lines are skipped because their braces
     * are string content, never block structure.
     */
    private fun scanKtorDsl(src: String): Map<String, Set<String>> {
        val dslCall = Regex(
            """\b(route|get|post|put|delete|patch|sse)(?:\(\s*"([^"]*)"\s*\)|\s*(?=\{))""",
        )
        val out = mutableMapOf<String, MutableSet<String>>()
        val stack = ArrayDeque<Pair<String, Int>>()
        var depth = 0
        var pendingRoute: String? = null
        for (raw in src.lineSequence()) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("*")) continue
            if (trimmed.contains("\"\"\"")) continue
            val codeOnly = raw.substringBefore("//")
            val braces = mutableListOf<Pair<Int, Char>>()
            var inString = false
            var escaped = false
            for ((index, ch) in codeOnly.withIndex()) {
                if (inString) {
                    if (escaped) {
                        escaped = false
                    } else if (ch == '\\') {
                        escaped = true
                    } else if (ch == '"') {
                        inString = false
                    }
                    continue
                }
                when (ch) {
                    '"' -> inString = true
                    '{', '}' -> braces += index to ch
                }
            }
            val matches = dslCall.findAll(codeOnly).toList()
            var matchIndex = 0
            var braceIndex = 0
            while (matchIndex < matches.size || braceIndex < braces.size) {
                val nextMatch = matches.getOrNull(matchIndex)?.range?.first ?: Int.MAX_VALUE
                val nextBrace = braces.getOrNull(braceIndex)?.first ?: Int.MAX_VALUE
                if (nextMatch < nextBrace) {
                    val match = matches[matchIndex++]
                    val verb = match.groupValues[1]
                    val arg = match.groupValues[2]
                    if (verb == "route") {
                        pendingRoute = arg
                    } else {
                        val composed = (stack.map { it.first } + arg).joinToString("")
                        if (composed.isNotEmpty()) {
                            val method = if (verb == "sse") "get" else verb
                            out.getOrPut(composed) { mutableSetOf() } += method
                        }
                    }
                } else {
                    val brace = braces[braceIndex++].second
                    if (brace == '{') {
                        depth++
                        if (pendingRoute != null) {
                            stack.addLast(pendingRoute to depth)
                            pendingRoute = null
                        }
                    } else {
                        depth--
                        while (stack.isNotEmpty() && stack.last().second > depth) {
                            stack.removeLast()
                        }
                    }
                }
            }
            pendingRoute = null
        }
        return out
    }

    private companion object {
        private val HTTP_VERBS = setOf("get", "post", "put", "delete", "patch", "head", "options")
    }
}
