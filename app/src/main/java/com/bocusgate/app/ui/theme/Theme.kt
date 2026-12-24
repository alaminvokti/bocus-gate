package com.bocusgate.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object QuestColors {
    val Background = Color(0xFFF7F7F7)
    val CardWhite = Color(0xFFFFFFFF)
    val Border = Color(0xFFE5E5E5)
    val LipGray = Color(0xFFD6D6D6)
    val SurfaceMuted = Color(0xFFF0F0F0)

    // Classic joyful game palette (Duolingo-inspired)
    val Green = Color(0xFF58CC02)
    val GreenLip = Color(0xFF46A302)
    val GreenShine = Color(0xFF7BE028)
    val GreenSoft = Color(0xFFE9FBD9)
    val GreenBorder = Color(0xFFA7EA70)

    val Blue = Color(0xFF1CB0F6)
    val BlueLip = Color(0xFF1899D6)
    val BlueSoft = Color(0xFFE3F5FF)
    val BlueBorder = Color(0xFF8BD8FF)

    val Orange = Color(0xFFFF9600)
    val OrangeLip = Color(0xFFD97B00)
    val OrangeSoft = Color(0xFFFFF3DD)
    val OrangeBorder = Color(0xFFFFCF7A)

    val Red = Color(0xFFFF4B4B)
    val RedLip = Color(0xFFDA2A2A)
    val RedSoft = Color(0xFFFFE5E5)
    val RedBorder = Color(0xFFFFA8A8)

    val Gold = Color(0xFFFFC800)
    val GoldLip = Color(0xFFDEAA00)
    val GoldSoft = Color(0xFFFFF8D6)
    val GoldBorder = Color(0xFFFFE066)

    val Purple = Color(0xFFCE82FF)
    val PurpleLip = Color(0xFFA558D9)
    val PurpleSoft = Color(0xFFF6EBFF)

    val Ink = Color(0xFF3C3C3C)
    val InkSoft = Color(0xFF6B6B6B)
    val InkMuted = Color(0xFF9E9E9E)

    // Heatmap levels
    val HeatEmpty = Color(0xFFEEEEEE)
    val HeatTier1 = Color(0xFFCFF6A6)
    val HeatTier2 = Color(0xFF8EE524)
    val HeatTier3 = Color(0xFF58CC02)
    val HeatGoalMet = Color(0xFFFFC800)
    val HeatGoalLip = Color(0xFFE0AB00)
}

private val QuestLightScheme = lightColorScheme(
    primary = QuestColors.Green,
    onPrimary = Color.White,
    secondary = QuestColors.Blue,
    onSecondary = Color.White,
    tertiary = QuestColors.Orange,
    onTertiary = Color.White,
    error = QuestColors.Red,
    onError = Color.White,
    background = QuestColors.Background,
    onBackground = QuestColors.Ink,
    surface = QuestColors.CardWhite,
    onSurface = QuestColors.Ink,
    surfaceVariant = QuestColors.SurfaceMuted,
    onSurfaceVariant = QuestColors.InkSoft,
    outline = QuestColors.Border
)

private val QuestTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
        color = QuestColors.Ink
    ),
    headlineMedium = TextStyle(
        fontSize = 21.sp,
        fontWeight = FontWeight.ExtraBold,
        color = QuestColors.Ink
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = QuestColors.Ink
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = QuestColors.InkSoft
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = QuestColors.InkSoft
    )
)

@Composable
fun BocusGateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = QuestLightScheme,
        typography = QuestTypography,
        content = content
    )
}

/**
 * Chunky white card with crisp 2dp border and solid 4dp bottom shadow lip.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = QuestColors.CardWhite,
    borderColor: Color = QuestColors.Border,
    lipColor: Color = QuestColors.LipGray,
    cornerRadius: Dp = 22.dp,
    lipHeight: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val cardModifier = if (onClick != null) {
        modifier.clickable { onClick() }
    } else {
        modifier
    }

    Box(modifier = cardModifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipHeight)
                .clip(shape)
                .background(lipColor)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight),
            color = backgroundColor,
            shape = shape,
            border = BorderStroke(2.dp, borderColor)
        ) {
            Column(content = content)
        }
    }
}

/**
 * Signature Duolingo-style 3D pressable button that physically depresses on tap.
 */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    faceColor: Color = QuestColors.Green,
    lipColor: Color = QuestColors.GreenLip,
    borderColor: Color? = null,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    lipHeight: Dp = 4.dp,
    height: Dp = 52.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val actualFace = if (enabled) faceColor else Color(0xFFE5E5E5)
    val actualLip = if (enabled) lipColor else Color(0xFFCDCDCD)
    val pressOffset = if (isPressed && enabled) lipHeight else 0.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .height(height + lipHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Bottom lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(actualLip)
        )
        // Top pressable face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(actualFace)
                .then(
                    if (borderColor != null && enabled) {
                        Modifier.border(2.dp, borderColor, shape)
                    } else if (!enabled) {
                        Modifier.border(2.dp, Color(0xFFD6D6D6), shape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
                content = content
            )
        }
    }
}

/**
 * Chunky Duolingo-style pill progress bar with glossy inner highlight stripe.
 */
@Composable
fun GlossyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    fillColor: Color = QuestColors.Green,
    shineColor: Color = QuestColors.GreenShine,
    trackColor: Color = Color(0xFFE5E5E5)
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
    ) {
        if (clamped > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped.coerceAtLeast(0.06f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(fillColor)
            ) {
                // Playful top gloss strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .height((height * 0.28f).coerceAtLeast(3.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(shineColor.copy(alpha = 0.65f))
                )
            }
        }
    }
}

/**
 * Playful crowned Quest buddy mascot drawn sharply with Compose Canvas.
 */
@Composable
fun QuestMascot(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    isGoalMet: Boolean = false,
    isLocked: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Crown
        val crownPath = Path().apply {
            moveTo(w * 0.28f, h * 0.27f)
            lineTo(w * 0.31f, h * 0.09f)
            lineTo(w * 0.43f, h * 0.19f)
            lineTo(w * 0.50f, h * 0.05f)
            lineTo(w * 0.57f, h * 0.19f)
            lineTo(w * 0.69f, h * 0.09f)
            lineTo(w * 0.72f, h * 0.27f)
            close()
        }
        drawPath(crownPath, color = QuestColors.Gold)
        drawRoundRect(
            color = QuestColors.GoldLip,
            topLeft = Offset(w * 0.28f, h * 0.24f),
            size = Size(w * 0.44f, h * 0.06f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawCircle(
            color = if (isGoalMet) QuestColors.Green else QuestColors.Red,
            radius = w * 0.032f,
            center = Offset(w * 0.50f, h * 0.19f)
        )

        // Round body shadow lip
        val bodyColor = when {
            isGoalMet -> QuestColors.Green
            isLocked -> QuestColors.Blue
            else -> QuestColors.Purple
        }
        val bodyLip = when {
            isGoalMet -> QuestColors.GreenLip
            isLocked -> QuestColors.BlueLip
            else -> QuestColors.PurpleLip
        }

        drawRoundRect(
            color = bodyLip,
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.34f, w * 0.34f)
        )
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(w * 0.14f, h * 0.27f),
            size = Size(w * 0.72f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.34f, w * 0.34f)
        )

        // Ear tufts
        val leftTuft = Path().apply {
            moveTo(w * 0.20f, h * 0.42f)
            lineTo(w * 0.16f, h * 0.26f)
            lineTo(w * 0.32f, h * 0.34f)
            close()
        }
        val rightTuft = Path().apply {
            moveTo(w * 0.80f, h * 0.42f)
            lineTo(w * 0.84f, h * 0.26f)
            lineTo(w * 0.68f, h * 0.34f)
            close()
        }
        drawPath(leftTuft, bodyColor)
        drawPath(rightTuft, bodyColor)

        // Soft tummy patch
        drawOval(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.30f, h * 0.66f),
            size = Size(w * 0.40f, h * 0.18f)
        )

        // Big expressive eyes
        drawCircle(Color.White, radius = w * 0.135f, center = Offset(w * 0.38f, h * 0.51f))
        drawCircle(Color.White, radius = w * 0.135f, center = Offset(w * 0.62f, h * 0.51f))

        drawCircle(Color(0xFF2B2B2B), radius = w * 0.072f, center = Offset(w * 0.40f, h * 0.52f))
        drawCircle(Color(0xFF2B2B2B), radius = w * 0.072f, center = Offset(w * 0.60f, h * 0.52f))

        drawCircle(Color.White, radius = w * 0.028f, center = Offset(w * 0.425f, h * 0.49f))
        drawCircle(Color.White, radius = w * 0.028f, center = Offset(w * 0.625f, h * 0.49f))

        // Rosy cheeks
        drawOval(
            color = Color(0xFFFF9EAA).copy(alpha = 0.85f),
            topLeft = Offset(w * 0.20f, h * 0.60f),
            size = Size(w * 0.11f, h * 0.06f)
        )
        drawOval(
            color = Color(0xFFFF9EAA).copy(alpha = 0.85f),
            topLeft = Offset(w * 0.69f, h * 0.60f),
            size = Size(w * 0.11f, h * 0.06f)
        )

        // Cute golden beak
        val beak = Path().apply {
            moveTo(w * 0.43f, h * 0.60f)
            lineTo(w * 0.57f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.72f)
            close()
        }
        drawPath(beak, color = QuestColors.Orange)
        val beakTop = Path().apply {
            moveTo(w * 0.43f, h * 0.60f)
            lineTo(w * 0.57f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.66f)
            close()
        }
        drawPath(beakTop, color = QuestColors.Gold)
    }
}
