package io.github.aedev.flow.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.aedev.flow.R
import kotlin.math.roundToInt

// SVG path data — a single unbreakable token, so the line-length rule cannot be satisfied by wrapping.
@Suppress("ktlint:standard:max-line-length")
private const val FLOW_INCOGNITO_GLYPH_PATH = "M17.06 13C15.2 13 13.64 14.33 13.24 16.1C12.29 15.69 11.42 15.8 10.76 16.09C10.35 14.31 8.79 13 6.94 13C4.77 13 3 14.79 3 17C3 19.21 4.77 21 6.94 21C9 21 10.68 19.38 10.84 17.32C11.18 17.08 12.07 16.63 13.16 17.34C13.34 19.39 15 21 17.06 21C19.23 21 21 19.21 21 17C21 14.79 19.23 13 17.06 13M6.94 19.86C5.38 19.86 4.13 18.58 4.13 17S5.39 14.14 6.94 14.14C8.5 14.14 9.75 15.42 9.75 17S8.5 19.86 6.94 19.86M17.06 19.86C15.5 19.86 14.25 18.58 14.25 17S15.5 14.14 17.06 14.14C18.62 14.14 19.88 15.42 19.88 17S18.61 19.86 17.06 19.86M22 10.5H2V12H22V10.5M15.53 2.63C15.31 2.14 14.75 1.88 14.22 2.05L12 2.79L9.77 2.05L9.72 2.04C9.19 1.89 8.63 2.17 8.43 2.68L6 9H18L15.56 2.68L15.53 2.63Z"

/** The Home logo and the wordmark beside it: a tap does what tapping the Home tab again does, a long-press switches Deep Flow. */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.homeLogoClicks(
    clickLabel: String,
    longClickLabel: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier = combinedClickable(onClickLabel = clickLabel, onLongClickLabel = longClickLabel, onClick = onClick, onLongClick = onLongClick)

private const val BADGE_ASPECT = 1.58f
private val BrandRed = Color(0xFFFF0000)
private val BrandWhite = Color(0xFFFFFFFF)

@Composable
internal fun FlowHeaderLogoIcon(
    isDeepFlowActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val shapeImage = ImageBitmap.imageResource(R.drawable.ic_flow_badge_shape)
    val glyphImage = ImageBitmap.imageResource(R.drawable.ic_flow_badge_glyph)

    val incognitoPath =
        remember {
            PathParser().parsePathString(FLOW_INCOGNITO_GLYPH_PATH).toPath()
        }

    val glyphAlpha by animateFloatAsState(
        targetValue = if (isDeepFlowActive) 0f else 1f,
        animationSpec = tween(durationMillis = 250),
        label = "deepFlowGlyphAlpha",
    )
    val incognitoAlpha by animateFloatAsState(
        targetValue = if (isDeepFlowActive) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "deepFlowIncognitoAlpha",
    )

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f

        // The badge spans 20.08 of the 24 logo units, centred on the same point the old vector used.
        val badgeWidth = 20.08f * sx
        val badgeHeight = badgeWidth / BADGE_ASPECT
        val dstOffset = IntOffset((1.96f * sx).roundToInt(), (12.38f * sy - badgeHeight / 2f).roundToInt())
        val dstSize = IntSize(badgeWidth.roundToInt(), badgeHeight.roundToInt())

        drawImage(
            image = shapeImage,
            dstOffset = dstOffset,
            dstSize = dstSize,
            colorFilter = ColorFilter.tint(BrandRed),
            filterQuality = FilterQuality.High,
        )
        if (glyphAlpha > 0f) {
            drawImage(
                image = glyphImage,
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = glyphAlpha,
                colorFilter = ColorFilter.tint(BrandWhite),
                filterQuality = FilterQuality.High,
            )
        }
        if (incognitoAlpha > 0f) {
            drawContext.canvas.save()
            drawContext.canvas.scale(sx, sy)
            val incognitoScale = 0.65f
            val incognitoOffset = 12f * (1f - incognitoScale)
            drawContext.canvas.translate(incognitoOffset, incognitoOffset)
            drawContext.canvas.scale(incognitoScale, incognitoScale)
            drawPath(path = incognitoPath, color = BrandWhite.copy(alpha = incognitoAlpha))
            drawContext.canvas.restore()
        }
    }
}
