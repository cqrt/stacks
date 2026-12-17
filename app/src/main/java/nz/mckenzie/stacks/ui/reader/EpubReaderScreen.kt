package nz.mckenzie.stacks.ui.reader

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nz.mckenzie.stacks.R
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.epub.EpubBook
import nz.mckenzie.stacks.ui.ReaderState
import nz.mckenzie.stacks.ui.StacksViewModel
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.ChevronGlyph
import nz.mckenzie.stacks.ui.components.MoreGlyph
import nz.mckenzie.stacks.ui.components.formatPercent
import nz.mckenzie.stacks.ui.components.formatCount

/**
 * Novels get the simplest thing that respects the book's own layout: its HTML
 * in a WebView, with type size and colours laid over the top.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EpubReaderScreen(vm: StacksViewModel, state: ReaderState.EpubReady) {
    val context = LocalContext.current
    val prefs by vm.settings.collectAsStateWithLifecycle()

    var book by remember { mutableStateOf<EpubBook?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    var chapter by remember { mutableIntStateOf(state.position.spine) }
    var ratio by remember { mutableFloatStateOf(state.position.scroll) }
    var chrome by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var contentsOpen by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var fontSize by remember { mutableFloatStateOf(prefs.fontSize) }
    var restore by remember { mutableFloatStateOf(state.position.scroll) }
    var lastSave by remember { mutableLongStateOf(0L) }

    val sheetState = rememberModalBottomSheetState()

    ReaderImmersive()

    LaunchedEffect(state.file) {
        runCatching {
            withContext(Dispatchers.IO) { EpubBook.open(state.file, context.cacheDir) }
        }.onSuccess { opened ->
            book = opened
            chapter = chapter.coerceIn(0, opened.chapters.size - 1)
        }.onFailure {
            failure = it.message ?: context.getString(R.string.epub_open_failed)
        }
    }

    val opened = book
    val chapters = opened?.chapters.orEmpty()
    val total = chapters.size.coerceAtLeast(1)

    fun save() {
        vm.recordPosition(
            state.book,
            state.format,
            StoredPosition(
                spine = chapter,
                scroll = ratio,
                pages = total,
                percent = ((chapter + ratio) / total).coerceIn(0f, 1f),
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose { vm.pushPosition(state.book, state.format) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            failure != null -> ReaderMessage(state.book.title, failure!!) { vm.closeReader() }
            opened == null -> ReaderLoading(state.book.title)
            else -> {
                val assetLoader = remember(opened) {
                    WebViewAssetLoader.Builder()
                        .addPathHandler(
                            "/book/",
                            WebViewAssetLoader.InternalStoragePathHandler(context, opened.root),
                        )
                        .build()
                }

                val chapterUrl = remember(opened, chapter) {
                    "https://appassets.androidplatform.net/book/" +
                        opened.urlPath(opened.chapters[chapter])
                }

                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = object : WebViewClientCompat() {
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: WebResourceRequest,
                                ): WebResourceResponse? {
                                    val loaded = assetLoader.shouldInterceptRequest(request.url)
                                    val path = request.url.path.orEmpty()
                                    val isPage = path.endsWith(".xhtml", true) ||
                                        path.endsWith(".html", true) ||
                                        path.endsWith(".htm", true)
                                    if (loaded == null || !isPage || loaded.data == null) return loaded
                                    val encoding = loaded.encoding
                                    if (encoding != null && !encoding.equals("utf-8", true) &&
                                        !encoding.equals("utf8", true)
                                    ) {
                                        return loaded
                                    }
                                    val patched = withViewport(loaded.data)
                                    return WebResourceResponse(
                                        loaded.mimeType ?: "application/xhtml+xml",
                                        loaded.encoding ?: "utf-8",
                                        patched.inputStream(),
                                    )
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest,
                                ): Boolean {
                                    val url = request.url
                                    if (url.host == "appassets.androidplatform.net") return false
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, url))
                                    }
                                    return true
                                }

                                override fun onPageFinished(view: WebView, url: String) {
                                    super.onPageFinished(view, url)
                                    applyReadingStyle(view, prefs, fontSize)
                                    view.evaluateJavascript(
                                        "window.scrollTo(0, $restore * Math.max(0, document.body.scrollHeight - window.innerHeight)); window.Stacks && window.Stacks.report(String(window.scrollY / Math.max(1, document.body.scrollHeight - window.innerHeight)));",
                                        null,
                                    )
                                }
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                domStorageEnabled = true
                                setSupportZoom(true)
                                builtInZoomControls = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            val web = this
                            setBackgroundColor(0xFF0F0F10.toInt())
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun report(value: String) {
                                        val next = value.toFloatOrNull() ?: return
                                        web.post {
                                            ratio = next.coerceIn(0f, 1f)
                                            val now = SystemClock.elapsedRealtime()
                                            if (now - lastSave > 900) {
                                                lastSave = now
                                                save()
                                            }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun tap(value: String, scrollable: String) {
                                        val fraction = value.toFloatOrNull() ?: return
                                        web.post {
                                            val canScroll = scrollable == "1"
                                            when {
                                                canScroll && fraction < 0.32f -> web.evaluateJavascript(
                                                    "window.scrollBy(0, -window.innerHeight * 0.85)", null,
                                                )
                                                canScroll && fraction > 0.68f -> web.evaluateJavascript(
                                                    "window.scrollBy(0, window.innerHeight * 0.85)", null,
                                                )
                                                !canScroll && fraction > 0.6f && chapter < total - 1 -> {
                                                    restore = 0f; ratio = 0f; chapter += 1; save()
                                                }
                                                !canScroll && fraction < 0.4f && chapter > 0 -> {
                                                    restore = 0f; ratio = 0f; chapter -= 1; save()
                                                }
                                                else -> chrome = !chrome
                                            }
                                        }
                                    }
                                },
                                "Stacks",
                            )
                            loadUrl(chapterUrl)
                            webView = web
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                LaunchedEffect(chapterUrl, opened) {
                    val view = webView ?: return@LaunchedEffect
                    if (view.url != chapterUrl) view.loadUrl(chapterUrl)
                }
                LaunchedEffect(fontSize) {
                    webView?.let { applyReadingStyle(it, prefs, fontSize) }
                }

                AnimatedVisibility(visible = chrome, enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                                .statusBarsPadding()
                                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = {
                                save()
                                vm.pushPosition(state.book, state.format)
                                vm.closeReader()
                            }) { BackGlyph(MaterialTheme.colorScheme.onBackground) }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = state.book.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = chapters.getOrNull(chapter)?.title.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    MoreGlyph(MaterialTheme.colorScheme.onBackground)
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.epub_contents)) },
                                        onClick = {
                                            menuOpen = false
                                            contentsOpen = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.epub_smaller_text)) },
                                        onClick = {
                                            fontSize = (fontSize - 1f).coerceAtLeast(13f)
                                            vm.setFontSize(fontSize)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.epub_larger_text)) },
                                        onClick = {
                                            fontSize = (fontSize + 1f).coerceAtMost(28f)
                                            vm.setFontSize(fontSize)
                                        },
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (chapter > 0) {
                                        restore = 0f
                                        ratio = 0f
                                        chapter -= 1
                                        save()
                                    }
                                },
                                enabled = chapter > 0,
                            ) { ChevronGlyph(MaterialTheme.colorScheme.onBackground, pointsLeft = true) }
                            Text(
                                text = stringResource(
                                    R.string.epub_chapter_of,
                                    chapter + 1,
                                    formatCount(total),
                                    formatPercent((chapter + ratio) / total),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            IconButton(
                                onClick = {
                                    if (chapter < total - 1) {
                                        restore = 0f
                                        ratio = 0f
                                        chapter += 1
                                        save()
                                    }
                                },
                                enabled = chapter < total - 1,
                            ) { ChevronGlyph(MaterialTheme.colorScheme.onBackground, pointsLeft = false) }
                        }
                    }
                }
            }
        }
    }

    if (contentsOpen && opened != null) {
        ModalBottomSheet(
            onDismissRequest = { contentsOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = stringResource(R.string.epub_contents),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 20.dp, bottom = 8.dp),
            )
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
            ) {
                itemsIndexed(opened.chapters) { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (index == chapter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (index != chapter) {
                            TextButton(onClick = {
                                contentsOpen = false
                                restore = 0f
                                ratio = 0f
                                chapter = index
                                save()
                            }) { Text(stringResource(R.string.epub_go)) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * EPUB pages are laid out for a desktop viewport unless the document says
 * otherwise, which is why a phone would otherwise show a 980px-wide page.
 * The viewport has to be there when the HTML is parsed, so it is added as the
 * page is served.
 */
private fun withViewport(source: java.io.InputStream): ByteArray {
    val text = source.use { it.readBytes().toString(Charsets.UTF_8) }
    if (text.contains("name=\"viewport\"", ignoreCase = true) ||
        text.contains("name='viewport'", ignoreCase = true)
    ) {
        return text.toByteArray(Charsets.UTF_8)
    }
    val meta = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>"
    val head = Regex("(?i)<head[^>]*>").find(text)
    val patched = if (head != null) {
        text.substring(0, head.range.last + 1) + meta + text.substring(head.range.last + 1)
    } else {
        meta + text
    }
    return patched.toByteArray(Charsets.UTF_8)
}

private fun applyReadingStyle(
    view: WebView,
    settings: nz.mckenzie.stacks.data.Settings,
    fontSize: Float,
) {
    val dark = when (settings.theme) {
        "light" -> false
        "system" -> (view.context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        else -> true
    }
    val background = if (dark) "#0F0F10" else "#FAF6EE"
    val colour = if (dark) "#ECE6DA" else "#1C1B19"
    val accent = if (dark) "#E0A458" else "#8A4F12"
    val css = """
        html, body { background: $background !important; color: $colour !important; }
        body { padding: 18px 20px 56px !important; line-height: 1.6 !important;
               font-size: ${fontSize.toInt()}px !important;
               -webkit-text-size-adjust: 100%; }
        img, video, table, svg { max-width: 100% !important; width: 100% !important; height: auto !important; }
        a { color: $accent !important; }
        p, div, span, li { background-color: transparent !important; }
        body { overflow-x: hidden !important; }
    """.trimIndent()
    val quoted = org.json.JSONObject.quote(css)
    view.evaluateJavascript(
        """
        (function() {
          var style = document.getElementById('stacks-style');
          if (!style) { style = document.createElement('style'); style.id = 'stacks-style'; document.head.appendChild(style); }
          style.textContent = $quoted;
          if (!window.__stacksTap) {
            window.__stacksTap = true;
            document.addEventListener('click', function(e) {
              if (e.target.closest && e.target.closest('a')) return;
              window.Stacks.tap(String(e.clientX / window.innerWidth), document.body.scrollHeight > window.innerHeight + 4 ? "1" : "0");
            });
            window.addEventListener('scroll', function() {
              window.Stacks.report(String(window.scrollY / Math.max(1, document.body.scrollHeight - window.innerHeight)));
            }, { passive: true });
          }
        })();
        """.trimIndent(),
        null,
    )
}








