package com.prernareels.studio.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object NeoColors {
    val BackdropTop = Color(0xFF0A0612)
    val BackdropMid = Color(0xFF140B24)
    val BackdropBot = Color(0xFF07040C)
    val CardSurfaceTop = Color(0xFF19102A)
    val CardSurfaceBot = Color(0xFF0E0918)
    val RaisedTop = Color(0xFF201436)
    val RaisedBot = Color(0xFF100A1B)
    val SunkenTop = Color(0xFF07040D)
    val SunkenBot = Color(0xFF140D22)
    val ShadowDark = Color(0xEB010004)
    val HighlightPurple = Color(0x555E34A8)
    val Yellow = Color(0xFFFFD60A)
    val YellowSoft = Color(0xFFF5B700)
    val Purple = Color(0xFF8B5CF6)
    val PurpleDeep = Color(0xFF5B21B6)
    val TextPrimary = Color(0xFFF8F5FF)
    val TextMuted = Color(0xFFA799C2)
}

/**
 * Draws authentic 3D soft-UI raised shadow (dark bottom-right + purple-lit top-left specular bevel).
 */
fun Modifier.neoRaised(
    cornerRadius: Dp = 32.dp,
    shadowBlur: Dp = 18.dp,
    offset: Dp = 7.dp,
    glowTint: Color = Color.Transparent,
): Modifier = this.drawBehind {
    val r = cornerRadius.toPx()
    val blur = shadowBlur.toPx()
    val off = offset.toPx()
    drawIntoCanvas { canvas ->
        // Dark bottom-right shadow
        val darkPaint = Paint().apply {
            isAntiAlias = true
            asFrameworkPaint().apply {
                color = android.graphics.Color.TRANSPARENT
                setShadowLayer(blur, off, off, NeoColors.ShadowDark.toArgb())
            }
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, darkPaint)

        // Subtle lit top-left purple/yellow bevel shadow
        val lightColor = if (glowTint != Color.Transparent) glowTint else NeoColors.HighlightPurple
        val lightPaint = Paint().apply {
            isAntiAlias = true
            asFrameworkPaint().apply {
                color = android.graphics.Color.TRANSPARENT
                setShadowLayer(blur * 0.85f, -off * 0.65f, -off * 0.65f, lightColor.toArgb())
            }
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, lightPaint)
    }
}

/**
 * Draws a recessed/sunken 3D groove (like the input box and segmented pill track).
 */
@Composable
fun NeoSunkenBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(NeoColors.SunkenTop, Color(0xFF0E0918), NeoColors.SunkenBot)
                )
            )
            .drawBehind {
                val r = cornerRadius.toPx()
                // Top inner shadow bevel (carved-in feel)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xBB000000), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.42f,
                    ),
                    cornerRadius = CornerRadius(r, r),
                )
                // Left inner shadow bevel
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0x88000000), Color.Transparent),
                        startX = 0f,
                        endX = size.width * 0.14f,
                    ),
                    cornerRadius = CornerRadius(r, r),
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x55000000), Color(0x188B5CF6), Color(0x388B5CF6))
                ),
                shape = shape,
            ),
        content = content,
    )
}

/**
 * Main 3D Floating Card container matching the user's Soft-UI reference design.
 */
@Composable
fun Neo3DCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 36.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .neoRaised(cornerRadius = cornerRadius, shadowBlur = 24.dp, offset = 9.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(NeoColors.CardSurfaceTop, Color(0xFF120B1F), NeoColors.CardSurfaceBot),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1600f),
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x558B5CF6), Color(0x18FFD60A), Color(0x285B21B6))
                ),
                shape = shape,
            ),
        content = content,
    )
}

/**
 * Recessed 3D Segmented Toggle Pill ("Sign in | Join", "Bio | PIN", "Setup | Demo").
 */
@Composable
fun NeoSegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(0.78f)
            .height(46.dp),
    ) {
        val halfWidth = maxWidth / 2
        val thumbOffset by animateDpAsState(
            targetValue = if (selectedIndex == 0) 0.dp else halfWidth - 4.dp,
            animationSpec = tween(260, easing = FastOutSlowInEasing),
            label = "neoThumb",
        )
        NeoSunkenBox(
            cornerRadius = 99.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Raised floating active thumb pill
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .offset(x = thumbOffset)
                    .width(halfWidth - 4.dp)
                    .fillMaxHeight()
                    .neoRaised(cornerRadius = 99.dp, shadowBlur = 8.dp, offset = 3.dp, glowTint = Color(0x38FFD60A))
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF281842), Color(0xFF170E28))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(Color(0x88FFD60A), Color(0x668B5CF6))),
                        CircleShape,
                    )
            )
            Row(Modifier.fillMaxSize()) {
                listOf(leftLabel, rightLabel).forEachIndexed { idx, label ->
                    val sel = selectedIndex == idx
                    val txtColor by animateColorAsState(
                        if (sel) NeoColors.Yellow else NeoColors.TextMuted,
                        animationSpec = tween(220),
                        label = "segColor",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = txtColor,
                            fontSize = 13.5.sp,
                            fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Iconic 3D Concave Medallion Ring with glowing curved Yellow-to-Purple arc + floating inner orb.
 */
@Composable
fun NeoOrbMedallion(
    progressSweep: Float = 0.24f,
    size: Dp = 152.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val sweepAnim by animateFloatAsState(
        targetValue = progressSweep.coerceIn(0.08f, 1f) * 360f,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "orbSweep",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(120), label = "orbScale")

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .let {
                if (onClick != null) it.clickable(interactionSource = interaction, indication = null) { onClick() }
                else it
            },
        contentAlignment = Alignment.Center,
    ) {
        // Outer raised halo ring
        Box(
            modifier = Modifier
                .fillMaxSize()
                .neoRaised(cornerRadius = size / 2, shadowBlur = 22.dp, offset = 8.dp, glowTint = Color(0x458B5CF6))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF1F1435), Color(0xFF0E0819)))
                )
                .border(1.dp, Color(0x338B5CF6), CircleShape),
        )
        // Curved recessed track + glowing Yellow->Purple arc inside the outer ring
        Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
            drawArc(
                color = Color(0x55000000),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(NeoColors.Purple, NeoColors.Yellow, NeoColors.Yellow, NeoColors.Purple)
                ),
                startAngle = -35f,
                sweepAngle = sweepAnim,
                useCenter = false,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        // Inner floating 3D medallion orb
        Box(
            modifier = Modifier
                .size(size * 0.64f)
                .neoRaised(cornerRadius = size * 0.32f, shadowBlur = 14.dp, offset = 5.dp, glowTint = Color(0x3DFFD60A))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF261840), Color(0xFF120B1F)))
                )
                .border(
                    1.2.dp,
                    Brush.linearGradient(listOf(Color(0x66FFD60A), Color(0x448B5CF6))),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * 3-dot progress pill indicator (elongated yellow active pill + subtle purple dots).
 */
@Composable
fun NeoStepDots(total: Int = 3, activeIndex: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val active = i == activeIndex
            val w by animateDpAsState(if (active) 26.dp else 7.dp, tween(240), label = "dotW")
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(w)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        if (active) Brush.horizontalGradient(listOf(NeoColors.Yellow, NeoColors.Purple))
                        else Brush.horizontalGradient(listOf(Color(0x448B5CF6), Color(0x448B5CF6)))
                    )
            )
        }
    }
}

/**
 * Raised 3D Circular Arrow Primary Button floating softly at the bottom of the card.
 */
@Composable
fun NeoCircleArrowButton(
    icon: ImageVector = Icons.AutoMirrored.Filled.ArrowForward,
    contentDescription: String = "Continue",
    size: Dp = 64.dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(110), label = "arrowScale")

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .neoRaised(cornerRadius = size / 2, shadowBlur = 18.dp, offset = 6.dp, glowTint = Color(0x55FFD60A))
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFDE3B), NeoColors.YellowSoft)
                )
            )
            .border(1.5.dp, Color(0xAAFFF3B0), CircleShape)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription,
            tint = Color(0xFF0A0612),
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * Soft atmospheric Black + Purple + faint Yellow backdrop behind the floating 3D card.
 */
@Composable
fun Neo3DBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NeoColors.BackdropTop, NeoColors.BackdropMid, NeoColors.BackdropBot)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x458B5CF6), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.14f),
                    radius = size.width * 0.68f,
                ),
                center = Offset(size.width * 0.12f, size.height * 0.14f),
                radius = size.width * 0.68f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x30FFD60A), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.84f),
                    radius = size.width * 0.62f,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.84f),
                radius = size.width * 0.62f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x385B21B6), Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.18f),
                    radius = size.width * 0.56f,
                ),
                center = Offset(size.width * 0.86f, size.height * 0.18f),
                radius = size.width * 0.56f,
            )
        }
        content()
    }
}
