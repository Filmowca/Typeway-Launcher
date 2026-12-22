package com.typeway.launcher.iconpack

import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/** Parsed icon pack `appfilter.xml` maps. Keys are `pkg/fully.qualified.Class` or package names. */
data class AppFilter(
    val components: Map<String, String>,
    val packages: Map<String, String>,
) {
    /**
     * Resolves a drawable name for an app: exact component match first (with leading-dot class
     * normalisation), then the package-level fallback. Returns null when the pack has no entry.
     */
    fun findDrawable(packageName: String, className: String): String? {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return null
        val cls = className.trim()
        val normalizedClass = IconPackParser.normalizeClassName(pkg, cls)
        return components["$pkg/$normalizedClass"]
            ?: components["$pkg/$cls"]
            ?: packages[pkg]
    }
}

/** Shared event builder used by both the pure DOM parser and Android's XmlPullParser adapter. */
class AppFilterBuilder {
    private val components = LinkedHashMap<String, String>()
    private val explicitPackages = LinkedHashMap<String, String>()
    private val implicitPackages = LinkedHashMap<String, String>()

    /**
     * Accepts:
     * - `ComponentInfo{pkg/cls}` and `ComponentInfo{pkg/.Cls}` (adds component + package fallback)
     * - `Package{pkg}` (explicit package fallback)
     * - plain `pkg/cls` / `pkg` forms
     *
     * Malformed or incomplete entries are ignored safely.
     */
    fun addEntry(component: String?, drawable: String?) {
        val rawComponent = component?.trim().orEmpty()
        val drawableName = drawable?.trim().orEmpty()
        if (rawComponent.isEmpty() || drawableName.isEmpty()) return

        when {
            rawComponent.startsWith("ComponentInfo{") && rawComponent.endsWith("}") -> {
                val inner = rawComponent.removePrefix("ComponentInfo{").removeSuffix("}").trim()
                addComponentOrPackage(inner, drawableName)
            }

            rawComponent.startsWith("Package{") && rawComponent.endsWith("}") -> {
                val pkg = rawComponent.removePrefix("Package{").removeSuffix("}").trim()
                if (IconPackParser.isValidPackageName(pkg)) explicitPackages[pkg] = drawableName
            }

            else -> addComponentOrPackage(rawComponent, drawableName)
        }
    }

    private fun addComponentOrPackage(inner: String, drawableName: String) {
        val slash = inner.indexOf('/')
        if (slash >= 0) {
            val pkg = inner.substring(0, slash).trim()
            val rawClass = inner.substring(slash + 1).trim()
            if (!IconPackParser.isValidPackageName(pkg) || !IconPackParser.isValidClassName(pkg, rawClass)) {
                return
            }
            val fullClass = IconPackParser.normalizeClassName(pkg, rawClass)
            components["$pkg/$fullClass"] = drawableName
            implicitPackages.putIfAbsent(pkg, drawableName)
        } else if (IconPackParser.isValidPackageName(inner)) {
            explicitPackages[inner] = drawableName
        }
    }

    fun build(): AppFilter = AppFilter(
        components = components.toMap(),
        packages = LinkedHashMap<String, String>().apply {
            putAll(implicitPackages)
            putAll(explicitPackages)
        },
    )
}

/** Pure JVM-testable parser for standard Android icon pack `appfilter.xml` documents. */
object IconPackParser {

    fun parse(xml: String): AppFilter {
        if (xml.isBlank()) return AppFilter(emptyMap(), emptyMap())
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                runCatching { isExpandEntityReferences = false }
            }
            val document = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
            val builder = AppFilterBuilder()
            val items = document.getElementsByTagName("item")
            for (index in 0 until items.length) {
                val element = items.item(index) as? Element ?: continue
                builder.addEntry(
                    component = element.getAttribute("component"),
                    drawable = element.getAttribute("drawable"),
                )
            }
            builder.build()
        }.getOrElse { AppFilter(emptyMap(), emptyMap()) }
    }

    fun normalizeClassName(packageName: String, className: String): String {
        val pkg = packageName.trim()
        val cls = className.trim()
        return if (cls.startsWith(".")) pkg + cls else cls
    }

    fun isValidPackageName(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || !pkg.contains('.')) return false
        if (pkg.startsWith('.') || pkg.endsWith('.')) return false
        return pkg.split('.').all { segment ->
            segment.isNotEmpty() && segment.all { it.isLetterOrDigit() || it == '_' }
        }
    }

    fun isValidClassName(packageName: String, className: String): Boolean {
        val pkg = packageName.trim()
        val raw = className.trim()
        if (raw.isEmpty() || raw == ".") return false
        val full = normalizeClassName(pkg, raw)
        if (full.startsWith('.') || full.endsWith('.')) return false
        return full.split('.').all { segment ->
            segment.isNotEmpty() && segment.all { it.isLetterOrDigit() || it == '_' || it == '$' }
        }
    }
}
