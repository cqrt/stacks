package nz.mckenzie.stacks.data.epub

import org.w3c.dom.Element
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * An EPUB unpacked into the app's cache, with its reading order worked out.
 * The WebView reads the files from there, so relative links inside the book
 * keep working.
 */
class EpubBook private constructor(
    val root: File,
    val title: String,
    val chapters: List<Chapter>,
) {
    data class Chapter(val href: String, val title: String)

    fun urlPath(chapter: Chapter): String =
        chapter.href.split('/').joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }

    companion object {
        fun open(file: File, cacheDir: File): EpubBook {
            val root = unpack(file, cacheDir)
            val container = File(root, "META-INF/container.xml")
            if (!container.exists()) throw EpubException("That EPUB is missing its container.")
            val containerDoc = parse(container)
            val rootfilePath = containerDoc.getElementsByTagName("rootfile")
                .item(0).let { (it as? Element)?.getAttribute("full-path") }
                ?: throw EpubException("That EPUB doesn't name its package file.")

            val opfFile = File(root, rootfilePath)
            val opf = parse(opfFile)
            val opfDir = rootfilePath.substringBeforeLast('/', "")

            val title = opf.getElementsByTagName("dc:title").item(0)?.textContent
                ?.takeIf { it.isNotBlank() }
                ?: file.nameWithoutExtension

            val manifest = HashMap<String, ManifestItem>()
            val items = opf.getElementsByTagName("item")
            for (i in 0 until items.length) {
                val item = items.item(i) as? Element ?: continue
                val id = item.getAttribute("id")
                if (id.isBlank()) continue
                manifest[id] = ManifestItem(
                    href = item.getAttribute("href"),
                    mediaType = item.getAttribute("media-type"),
                    properties = item.getAttribute("properties"),
                )
            }

            val spineIds = ArrayList<String>()
            val spineItems = opf.getElementsByTagName("itemref")
            for (i in 0 until spineItems.length) {
                val item = spineItems.item(i) as? Element ?: continue
                if (item.getAttribute("linear").equals("no", ignoreCase = true)) continue
                spineIds.add(item.getAttribute("idref"))
            }

            val titles = runCatching { readToc(root, opfDir, manifest) }.getOrDefault(emptyMap())

            val chapters = spineIds.mapNotNull { id ->
                val item = manifest[id] ?: return@mapNotNull null
                val path = resolve(opfDir, item.href) ?: return@mapNotNull null
                Chapter(href = path, title = titles[path].orEmpty())
            }

            if (chapters.isEmpty()) throw EpubException("That EPUB has no readable chapters.")

            val named = chapters.mapIndexed { index, chapter ->
                if (chapter.title.isBlank()) chapter.copy(title = "Chapter ${index + 1}") else chapter
            }
            return EpubBook(root, title, named)
        }

        private data class ManifestItem(val href: String, val mediaType: String, val properties: String)

        private fun unpack(file: File, cacheDir: File): File {
            val key = sha1("${file.absolutePath}:${file.length()}:${file.lastModified()}")
            val root = File(cacheDir, "epub/$key")
            val marker = File(root, ".stacks-ready")
            if (marker.exists()) return root

            root.deleteRecursively()
            root.mkdirs()
            ZipInputStream(file.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    if (name.isBlank() || name.endsWith("/")) continue
                    val target = File(root, name)
                    val canonicalRoot = root.canonicalPath + File.separator
                    if (!target.canonicalPath.startsWith(canonicalRoot)) {
                        zip.closeEntry()
                        continue
                    }
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { out -> zip.copyTo(out) }
                    zip.closeEntry()
                }
            }
            marker.writeText("ok")
            return root
        }

        private fun readToc(root: File, opfDir: String, manifest: Map<String, ManifestItem>): Map<String, String> {
            val byPath = LinkedHashMap<String, String>()

            // EPUB 2's NCX first: it is the most reliable source of titles.
            val ncx = manifest.values.firstOrNull { it.mediaType == "application/x-dtbncx+xml" }
            if (ncx != null) {
                val file = resolve(opfDir, ncx.href)?.let { File(root, it) }
                if (file != null && file.exists()) {
                    val doc = parse(file)
                    val navPoints = doc.getElementsByTagName("navPoint")
                    for (i in 0 until navPoints.length) {
                        val point = navPoints.item(i) as? Element ?: continue
                        val label = point.getElementsByTagName("text").item(0)?.textContent?.trim()
                        val content = point.getElementsByTagName("content").item(0) as? Element ?: continue
                        val src = content.getAttribute("src").substringBefore('#')
                        val path = resolve(opfDir, src) ?: continue
                        if (!label.isNullOrBlank()) byPath.putIfAbsent(path, label)
                    }
                }
            }

            // EPUB 3's nav document, for books without an NCX.
            if (byPath.isEmpty()) {
                val nav = manifest.values.firstOrNull { it.properties.split(' ').contains("nav") }
                if (nav != null) {
                    val file = resolve(opfDir, nav.href)?.let { File(root, it) }
                    if (file != null && file.exists()) {
                        val doc = parse(file)
                        val links = doc.getElementsByTagName("a")
                        for (i in 0 until links.length) {
                            val link = links.item(i) as? Element ?: continue
                            val href = link.getAttribute("href").substringBefore('#')
                            val path = resolve(opfDir, href) ?: continue
                            val label = link.textContent?.trim()
                            if (!label.isNullOrBlank()) byPath.putIfAbsent(path, label)
                        }
                    }
                }
            }
            return byPath
        }

        private fun parse(file: File): org.w3c.dom.Document {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isExpandEntityReferences = false
            }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            return factory.newDocumentBuilder().parse(file)
        }

        /** A href inside the package, resolved to a path from the unpacked root. */
        internal fun resolve(baseDir: String, href: String): String? {
            if (href.isBlank()) return null
            if (href.startsWith("http://") || href.startsWith("https://") || href.startsWith("data:")) return null
            val clean = java.net.URLDecoder.decode(href.substringBefore('#'), "UTF-8")
            val parts = ArrayList<String>()
            if (baseDir.isNotBlank()) parts.addAll(baseDir.split('/').filter { it.isNotEmpty() })
            for (segment in clean.split('/')) {
                when (segment) {
                    "", "." -> Unit
                    ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.size - 1)
                    else -> parts.add(segment)
                }
            }
            return parts.joinToString("/")
        }

        private fun sha1(value: String): String =
            MessageDigest.getInstance("SHA-1").digest(value.toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}

class EpubException(message: String, cause: Throwable? = null) : Exception(message, cause)
