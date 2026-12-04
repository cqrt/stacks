package nz.mckenzie.stacks.ui.reader

import android.app.Activity
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import nz.mckenzie.stacks.ui.components.BookCover
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nz.mckenzie.stacks.data.PageLoad
import nz.mckenzie.stacks.data.ReadDirection
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.comic.ComicArchive
import nz.mckenzie.stacks.ui.NeighbourState
import nz.mckenzie.stacks.ui.ReaderState
import nz.mckenzie.stacks.ui.StacksViewModel
import nz.mckenzie.stacks.ui.components.BackGlyph
import nz.mckenzie.stacks.ui.components.ChevronGlyph
import nz.mckenzie.stacks.ui.components.MoreGlyph

@Composable
fun ComicReaderScreen(vm: StacksViewModel, state: ReaderState.ComicReady) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var archive by remember { mutableStateOf<ComicArchive?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    var chrome by remember { mutableStateOf(false) }
    var chromeMenu by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var rtl by remember { mutableStateOf(settings.readDirection == ReadDirection.RightToLeft) }

    LaunchedEffect(state.file) {
        runCatching { withContext(Dispatchers.IO) { ComicArchive.open(state.file) } }
            .onSuccess { archive = it }
            .onFailure { failure = it.message ?: "The comic couldn't be opened." }
    }
    DisposableEffect(archive) {
        val opened = archive
        onDispose { opened?.close() }
    }

    KeepScreenAwake()

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val opened = archive
        when {
            failure != null -> ReaderMessage(state.book.title, failure!!) { vm.closeReader() }
            opened == null -> ReaderLoading(state.book.title)
            else -> {
                val count = opened.pages.size
                val start = state.position.page.coerceIn(0, (count - 1).coerceAtLeast(0))
                val pagerState = androidx.compose.foundation.pager.rememberPagerState(
                    initialPage = start,
                ) { count }

                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { page ->
                        if (count > 0) {
                            vm.recordPosition(
                                state.book,
                                state.format,
                                StoredPosition(
                                    page = page,
                                    pages = count,
                                    percent = (page + 1f) / count,
                                ),
                            )
                        }
                    }
                }
                DisposableEffect(Unit) {
                    onDispose { vm.pushPosition(state.book, state.format) }
                }

                HorizontalPager(
                    state = pagerState,
                    reverseLayout = rtl,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { index ->
                    ComicPage(
                        vm = vm,
                        archive = opened,
                        index = index,
                        onTap = { fraction ->
                            val forward = if (rtl) (1f - fraction) > 0.6f else fraction > 0.6f
                            val backward = if (rtl) fraction > 0.6f else fraction < 0.4f
                            when {
                                forward && pagerState.currentPage < count - 1 -> scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                                backward && pagerState.currentPage > 0 -> scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                                forward -> showEnd = true
                                else -> chrome = !chrome
                            }
                        },
                    )
                }

                AnimatedVisibility(visible = chrome, enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.92f), Color.Transparent),
                                    ),
                                )
                                .statusBarsPadding()
                                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = {
                                vm.pushPosition(state.book, state.format)
                                vm.closeReader()
                            }) { BackGlyph(Color.White) }
                            Text(
                                text = state.book.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box {
                                IconButton(onClick = { chromeMenu = true }) {
                                    MoreGlyph(Color.White)
                                }
                                DropdownMenu(expanded = chromeMenu, onDismissRequest = { chromeMenu = false }) {
                                    vm.nextIssue?.let { next ->
                                        DropdownMenuItem(
                                            text = { Text("Next issue") },
                                            onClick = {
                                                chromeMenu = false
                                                vm.openNextIssue()
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (rtl) "Read left to right" else "Read right to left") },
                                        onClick = {
                                            chromeMenu = false
                                            rtl = !rtl
                                            scope.launch { pagerState.scrollToPage(0) }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Back to the first page") },
                                        onClick = {
                                            chromeMenu = false
                                            scope.launch { pagerState.scrollToPage(0) }
                                        },
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.95f)),
                                    ),
                                )
                                .navigationBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                                    enabled = pagerState.currentPage > 0,
                                ) { ChevronGlyph(Color.White, pointsLeft = true) }
                                Slider(
                                    value = pagerState.currentPage.toFloat(),
                                    onValueChange = { value ->
                                        scope.launch { pagerState.scrollToPage(value.toInt()) }
                                    },
                                    valueRange = 0f..(count - 1).coerceAtLeast(1).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(count - 1)) } },
                                    enabled = pagerState.currentPage < count - 1,
                                ) { ChevronGlyph(Color.White, pointsLeft = false) }
                            }
                            Text(
                                text = "${pagerState.currentPage + 1} / $count",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }

                if (showEnd) {
                    EndOfIssue(
                        vm = vm,
                        book = state.book,
                        onClose = { showEnd = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun ComicPage(
    vm: StacksViewModel,
    archive: ComicArchive,
    index: Int,
    onTap: (Float) -> Unit,
) {
    var scale by remember(index) { mutableFloatStateOf(1f) }
    var offset by remember(index) { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val targetWidth = with(androidx.compose.ui.platform.LocalDensity.current) {
            (maxWidth.toPx() * 1.25f).toInt().coerceIn(720, 2400)
        }
        val load by produceState<PageLoad>(initialValue = PageLoad.Loading, index, targetWidth) {
            value = vm.images.page(archive, index, targetWidth)
        }
        val transformState = rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 5f)
            offset = if (scale <= 1.01f) Offset.Zero else {
                Offset(offset.x + pan.x, offset.y + pan.y)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .transformable(
                    state = transformState,
                    // While the page is unzoomed, sideways drags belong to the pager.
                    canPan = { scale > 1.01f },
                )
                .pointerInput(index) {
                    detectTapGestures(
                        onTap = { onTap(it.x / size.width) },
                        onDoubleTap = { point ->
                            if (scale > 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                                offset = Offset(
                                    (size.width / 2f - point.x) * 1.4f,
                                    (size.height / 2f - point.y) * 1.4f,
                                )
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            when (val page = load) {
                PageLoad.Loading -> CircularProgressIndicator(
                    color = Color.White.copy(alpha = 0.5f),
                    strokeWidth = 2.dp,
                )

                is PageLoad.Failed -> Text(
                    text = page.message,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(32.dp),
                )

                is PageLoad.Ready -> {
                    val bitmap = page.bitmap
                    if (bitmap.height.toFloat() / bitmap.width > 2.1f) {
                    // A webtoon page: fit the width, scroll down it.
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun KeepScreenAwake() {
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
internal fun ReaderLoading(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color.White.copy(alpha = 0.7f), strokeWidth = 2.dp)
            Spacer(Modifier.height(14.dp))
            Text(title, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}

@Composable
internal fun ReaderMessage(title: String, message: String, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = Color.White, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Text(message, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
        androidx.compose.material3.Button(onClick = onClose) { Text("Back to the shelf") }
    }
}




@Composable
private fun EndOfIssue(vm: StacksViewModel, book: Book, onClose: () -> Unit) {
    val next = vm.nextIssue
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .pointerInput(Unit) { detectTapGestures { onClose() } },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(18.dp),
        ) {
            Text(
                text = "End of the issue",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            book.series?.let { series ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(series)
                        book.seriesIndex?.let { index ->
                            append(" · Book ")
                            append(if (index % 1.0 == 0.0) index.toInt().toString() else index.toString())
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(16.dp))
            when {
                vm.neighbourState == NeighbourState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Looking for the next issue…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                vm.neighbourState == NeighbourState.Ready && next != null -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(
                        path = next.thumbnailPath,
                        title = next.title,
                        images = vm.images,
                        corner = 6.dp,
                        modifier = Modifier
                            .width(44.dp)
                            .aspectRatio(2f / 3f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = next.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        next.seriesIndex?.let { index ->
                            Text(
                                text = "Book " + if (index % 1.0 == 0.0) index.toInt().toString() else index.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onClose()
                            vm.openNextIssue()
                        },
                        shape = RoundedCornerShape(999.dp),
                    ) { Text("Read next") }
                }

                else -> Text(
                    text = if (book.series == null) {
                        "This one isn't in a series."
                    } else {
                        "The next issue isn't on the shelf, or the server is out of reach."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                Text("Not now")
            }
        }
    }
}

