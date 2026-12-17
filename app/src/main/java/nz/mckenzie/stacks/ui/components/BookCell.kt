package nz.mckenzie.stacks.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nz.mckenzie.stacks.data.Images
import nz.mckenzie.stacks.data.StoredPosition
import nz.mckenzie.stacks.data.calibre.Book
import nz.mckenzie.stacks.ui.theme.ReadGreen

/** Shared geometry of one bookcase cell, in dp. */
private val InnerPad = 11.dp
private val TopDepth = 10.dp
private val BookOverlap = 5.dp
private val FaceHeight = 44.dp
private val BareLip = 16.dp
private val ShadowDepth = 18.dp
private val TitleTop = 5.dp
private val TitleHeight = 34.dp
private val BackInset = 2.5.dp

private val ShelfLabel = Color(0xFFFBF2E2)

private var castShadowBlur = -1f
private var castShadowPaint: Paint? = null

private fun softShadowPaint(blurPx: Float, alpha: Int): Paint {
    val paint = castShadowPaint?.takeIf { castShadowBlur == blurPx } ?: Paint().apply {
        color = android.graphics.Color.BLACK
        isAntiAlias = true
        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }.also {
        castShadowBlur = blurPx
        castShadowPaint = it
    }
    paint.alpha = alpha
    return paint
}

private fun shelfFaceHeight(showTitle: Boolean): Dp = if (showTitle) FaceHeight else BareLip

/** Height of one row of the bookcase at a given cell width. */
internal fun shelfCellHeight(width: Dp, showTitle: Boolean): Dp {
    val coverHeight = (width - InnerPad * 2) * 1.5f
    return coverHeight + (TopDepth - BookOverlap) + shelfFaceHeight(showTitle) + ShadowDepth
}

/**
 * One book standing on the wooden bookcase shelf. The cover sits half-way
 * back on the board's top face, the shelf lip carries the title, and the
 * board throws its shadow on the panel below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCell(
    book: Book,
    images: Images,
    progress: StoredPosition?,
    onClick: () -> Unit,
    coverPath: String? = book.coverPath ?: book.thumbnailPath,
    decodeWidth: Int = 420,
    onLongClick: (() -> Unit)? = null,
    showReadMark: Boolean = false,
    woodTone: WoodTone = WoodTone.Oak,
    column: Int = 0,
    columns: Int = 3,
    row: Int = 0,
    showTitle: Boolean = true,
) {
    val board = rememberWoodBitmap(woodTone.boardRes)
    val finished = (progress?.percent ?: 0f) >= 0.995f
    val faceHeight = shelfFaceHeight(showTitle)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        val coverHeight = (maxWidth - InnerPad * 2) * 1.5f
        val cellHeight = shelfCellHeight(maxWidth, showTitle)

        Canvas(Modifier.matchParentSize()) {
            drawShelfBoard(
                board = board,
                originX = column * size.width,
                originY = row * size.height,
                cellW = size.width,
                coverBottom = coverHeight.toPx(),
                topDepth = TopDepth.toPx(),
                overlap = BookOverlap.toPx(),
                faceHeight = faceHeight.toPx(),
                shadowDepth = ShadowDepth.toPx(),
                backInset = BackInset.toPx(),
                innerPad = InnerPad.toPx(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(cellHeight),
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = InnerPad)
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .shadow(9.dp, RoundedCornerShape(3.dp), clip = false),
            ) {
                BookCover(
                    path = coverPath,
                    title = book.title,
                    images = images,
                    targetWidth = decodeWidth,
                    corner = 3.dp,
                    modifier = Modifier.fillMaxSize(),
                )
                // Shade thrown down by the board above.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent),
                            ),
                        ),
                )
                val fraction = progress?.percent ?: 0f
                if (fraction > 0.004f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
                // Hangs over the cover's top right corner, so a finished book
                // stands out while the shelf is being scanned.
                if (finished && showReadMark) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 9.dp, y = (-9).dp)
                            .size(26.dp)
                            .shadow(2.dp, CircleShape)
                            .background(MaterialTheme.colorScheme.background, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(ReadGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        TickGlyph(Color.White, size = 15.dp)
                    }
                }
            }
            Spacer(Modifier.height(TopDepth - BookOverlap))
            if (showTitle) {
                Spacer(Modifier.height(TitleTop))
                Box(
                    modifier = Modifier
                        .padding(horizontal = InnerPad + 1.dp)
                        .height(TitleHeight),
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall.copy(lineHeight = 17.sp),
                        color = ShelfLabel,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(faceHeight - TitleTop - TitleHeight))
            } else {
                Spacer(Modifier.height(faceHeight))
            }
            Spacer(Modifier.height(ShadowDepth))
        }
    }
}

/** An empty stretch of shelf that finishes the last, partly filled row. */
@Composable
fun ShelfFiller(
    woodTone: WoodTone,
    column: Int,
    row: Int,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    val board = rememberWoodBitmap(woodTone.boardRes)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val coverHeight = (maxWidth - InnerPad * 2) * 1.5f
        val cellHeight = shelfCellHeight(maxWidth, showTitle)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(cellHeight),
        ) {
            drawShelfBoard(
                board = board,
                originX = column * size.width,
                originY = row * size.height,
                cellW = size.width,
                coverBottom = coverHeight.toPx(),
                topDepth = TopDepth.toPx(),
                overlap = BookOverlap.toPx(),
                faceHeight = shelfFaceHeight(showTitle).toPx(),
                shadowDepth = ShadowDepth.toPx(),
                backInset = BackInset.toPx(),
                innerPad = InnerPad.toPx(),
                hasBook = false,
            )
        }
    }
}

/**
 * Draws one cell's piece of the board in absolute coordinates, so the grain
 * runs on uninterrupted from cell to cell across the row.
 */
internal fun DrawScope.drawShelfBoard(
    board: ImageBitmap?,
    originX: Float,
    originY: Float,
    cellW: Float,
    coverBottom: Float,
    topDepth: Float,
    overlap: Float,
    faceHeight: Float,
    shadowDepth: Float,
    backInset: Float,
    innerPad: Float,
    hasBook: Boolean = true,
) {
    val topBack = coverBottom - overlap
    val topFront = topBack + topDepth
    val faceBottom = topFront + faceHeight
    translate(left = -originX, top = -originY) {
        val x0 = originX
        val x1 = originX + cellW
        val yBack = originY + topBack
        val yFront = originY + topFront
        val yBottom = originY + faceBottom
        val tile = board?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }

        // The book's own shadow, thrown down and to the right across the panel.
        if (hasBook) {
            val corner = 3.dp.toPx()
            val painter = softShadowPaint(7.dp.toPx(), 128)
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRoundRect(
                    originX + innerPad + 3.dp.toPx(),
                    originY + 4.dp.toPx(),
                    originX + cellW - innerPad + 5.dp.toPx(),
                    originY + coverBottom + 6.dp.toPx(),
                    corner,
                    corner,
                    painter,
                )
            }
        }

        // The top face of the board, narrower where it meets the back panel.
        val topPath = Path().apply {
            moveTo(x0 + backInset, yBack)
            lineTo(x1 - backInset, yBack)
            lineTo(x1, yFront)
            lineTo(x0, yFront)
            close()
        }
        if (tile != null) {
            drawPath(topPath, tile)
        } else {
            drawPath(topPath, Color(0xFF5a3d22))
        }
        drawPath(topPath, Color(0xFF241408).copy(alpha = 0.10f))
        drawPath(
            topPath,
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.56f),
                    Color.Black.copy(alpha = 0.10f),
                    Color(0xFFFFE4B2).copy(alpha = 0.08f),
                    Color(0xFFFFE4B2).copy(alpha = 0.14f),
                    Color.Black.copy(alpha = 0.2f),
                ),
                startY = yBack,
                endY = yFront,
            ),
        )

        // The book's contact shadow, at the middle of the board.
        if (hasBook) {
            val centreX = originX + cellW / 2f
            val shadowWidth = (cellW - innerPad * 2) + 10.dp.toPx()
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Black.copy(alpha = 0.32f),
                        Color.Transparent,
                    ),
                    center = Offset(centreX, originY + coverBottom + 1.dp.toPx()),
                    radius = shadowWidth * 0.62f,
                ),
                topLeft = Offset(centreX - shadowWidth / 2f, originY + coverBottom - 4.dp.toPx()),
                size = Size(shadowWidth, topDepth * 0.95f),
            )
        }

        // The front lip of the board.
        val faceTopLeft = Offset(x0, yFront)
        val faceSize = Size(cellW, faceHeight)
        if (tile != null) {
            drawRect(tile, faceTopLeft, faceSize)
        } else {
            drawRect(Color(0xFF4a301a), faceTopLeft, faceSize)
        }
        // The lip is in shade under its own overhang, so deepen it a little.
        drawRect(Color(0xFF1E1006).copy(alpha = 0.22f), faceTopLeft, faceSize)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFE4B2).copy(alpha = 0.12f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.30f),
                    Color.Black.copy(alpha = 0.62f),
                ),
                startY = yFront,
                endY = yBottom,
            ),
            topLeft = faceTopLeft,
            size = faceSize,
        )
        val lipShade = 5.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent),
                startY = yFront,
                endY = yFront + lipShade,
            ),
            topLeft = faceTopLeft,
            size = Size(cellW, lipShade),
        )
        // Lit bevel along the front edge.
        drawRect(
            color = Color(0xFFFFEBD0).copy(alpha = 0.38f),
            topLeft = Offset(x0, yFront),
            size = Size(cellW, 1.4.dp.toPx()),
        )

        // The shadow the board drops onto the panel below.
        drawRect(
            color = Color.Black.copy(alpha = 0.72f),
            topLeft = Offset(x0, yBottom),
            size = Size(cellW, 1.6.dp.toPx()),
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.76f),
                    Color.Black.copy(alpha = 0.58f),
                    Color.Black.copy(alpha = 0.34f),
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                startY = yBottom,
                endY = yBottom + shadowDepth,
            ),
            topLeft = Offset(x0, yBottom),
            size = Size(cellW, shadowDepth),
        )
    }
}
