package org.medtroniclabs.uhis.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FragmentViewLifecycleConventionTest {
    @Test
    fun fragmentBindings_useViewBindingDelegate() {
        val violations = baseFragmentSources().flatMap { source ->
            buildList {
                unmanagedBindingProperty.findAll(source.contents).forEach { match ->
                    add("${source.path}:${lineNumber(source.contents, match)} has an unmanaged ViewBinding property")
                }
                unmanagedInferredBindingProperty.findAll(source.contents).forEach { match ->
                    add("${source.path}:${lineNumber(source.contents, match)} has an unmanaged ViewBinding property")
                }
            }
        }

        assertTrue(
            "Fragment bindings must use `binding by viewBinding<...>()`:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun fragments_useLifecycleAwareBaseClass() {
        val baseClassFiles =
            setOf(
                "org/medtroniclabs/uhis/ui/BaseFragment.kt",
                "org/medtroniclabs/uhis/ui/BaseDialogFragment.kt",
                "org/medtroniclabs/uhis/ui/BaseBottomSheetDialogFragment.kt",
            )
        val violations =
            kotlinSources()
                .filterNot { it.path in baseClassFiles }
                .filter { directAndroidXFragmentDeclaration.containsMatchIn(it.contents) }
                .map(KotlinSource::path)

        assertTrue(
            "Fragments must extend a lifecycle-aware base class so view delegates are cleared:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun fragments_doNotObserveBeyondViewLifecycle() {
        val violations = baseFragmentSources().flatMap { source ->
            val executableSource =
                source.contents
                    .lineSequence()
                    .map { it.substringBefore("//") }
                    .joinToString("\n")
            unsafeLifecyclePatterns.mapNotNull { (description, pattern) ->
                pattern.find(executableSource)?.let { match ->
                    val line = executableSource.take(match.range.first).count { it == '\n' } + 1
                    "${source.path}:$line uses $description"
                }
            }
        }

        assertTrue(
            "View callbacks must stop at onDestroyView:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun viewRetainingFields_areReleasedAtOnDestroyView() {
        val violations = baseFragmentSources().flatMap { source ->
            buildList {
                if (unmanagedTagListReference.containsMatchIn(source.contents)) {
                    add("${source.path} must use `by viewReference<TagListCustomView>()`")
                }
                if (datePickerReference.containsMatchIn(source.contents) && !datePickerCleanup.containsMatchIn(source.contents)) {
                    add("${source.path} must dismiss and clear datePickerDialog in onDestroyView")
                }
            }
        }

        assertTrue(
            "View-retaining fields must be lifecycle-managed:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun kotlinSources(): List<KotlinSource> =
        sourceRoot
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { KotlinSource(it.relativeTo(sourceRoot).path, it.readText()) }
            .toList()

    private fun baseFragmentSources(): List<KotlinSource> =
        kotlinSources()
            .filter { baseFragmentDeclaration.containsMatchIn(it.contents) }

    private fun lineNumber(
        contents: String,
        match: MatchResult,
    ): Int = contents.take(match.range.first).count { it == '\n' } + 1

    private data class KotlinSource(
        val path: String,
        val contents: String,
    )

    companion object {
        private val sourceRoot =
            sequenceOf(File("src/main/java"), File("app/src/main/java"))
                .firstOrNull(File::isDirectory)
                ?: error("Unable to locate the main Kotlin source directory")

        private val baseFragmentDeclaration =
            Regex(""":\s*(?:BaseFragment|BaseDialogFragment|BaseBottomSheetDialogFragment)\s*\(""")
        private val directAndroidXFragmentDeclaration =
            Regex(""":\s*(?:Fragment|DialogFragment|BottomSheetDialogFragment)\s*\(""")
        private val unmanagedBindingProperty =
            Regex(
                """(?m)^ {4}(?:(?:public|private|protected|internal)\s+)?(?:lateinit\s+)?(?:var|val)\s+\w+\s*:\s*\w+Binding\??(?:\s*=.*)?$""",
            )
        private val unmanagedInferredBindingProperty =
            Regex(
                """(?m)^ {4}(?:(?:public|private|protected|internal)\s+)?(?:var|val)\s+\w+\s*=\s*\w+Binding\.(?:inflate|bind)\s*\(""",
            )
        private val unmanagedTagListReference = Regex("""lateinit\s+var\s+\w+\s*:\s*TagListCustomView""")
        private val datePickerReference = Regex("""var\s+datePickerDialog\s*:\s*DatePickerDialog\?""")
        private val datePickerCleanup = Regex("""datePickerDialog\?\.dismiss\(\)[\s\S]*datePickerDialog\s*=\s*null""")
        private val unsafeLifecyclePatterns =
            mapOf(
                "observe(this)" to Regex("""\.observe\(\s*this(?:@\w+)?\s*\)"""),
                "observeForever" to Regex("""\.observeForever\s*\("""),
                "Fragment.lifecycleScope" to Regex("""(?<!viewLifecycleOwner\.)\blifecycleScope\.launch\s*\{"""),
            )
    }
}
