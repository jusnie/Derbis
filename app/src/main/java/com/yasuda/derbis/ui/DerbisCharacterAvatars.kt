package com.yasuda.derbis.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.yasuda.derbis.feature.collab.CollabAvatarIcon

internal fun avatarCategoryLabelIcon(category: String): ImageVector = when (category) {
    "Pet" -> Icons.Rounded.Pets
    "Human" -> Icons.Rounded.Person
    "Species" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.GridView
}

@Composable
internal fun AnimatedDerbisUserIcon(
    icon: CollabAvatarIcon,
    size: Dp,
    active: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        if (d <= 2f) return@Canvas
        when (icon) {
            CollabAvatarIcon.Cat -> drawCatAvatar(d)
            CollabAvatarIcon.Puppy -> drawPuppyAvatar(d)
            CollabAvatarIcon.Bunny -> drawBunnyAvatar(d)
            CollabAvatarIcon.Fox -> drawFoxAvatar(d)
            CollabAvatarIcon.Luna -> drawLunaHumanAvatar(d)
            CollabAvatarIcon.Kai -> drawKaiHumanAvatar(d)
            CollabAvatarIcon.Nova -> drawNovaHumanAvatar(d)
            CollabAvatarIcon.DJ -> drawDjHumanAvatar(d)
            CollabAvatarIcon.Panda -> drawPandaAvatar(d)
            CollabAvatarIcon.Frog -> drawFrogAvatar(d)
            CollabAvatarIcon.Alien -> drawAlienAvatar(d)
            CollabAvatarIcon.Robot -> drawRobotAvatar(d)
        }
    }
}

private fun DrawScope.drawAvatarBackdrop(
    d: Float,
    top: Color,
    bottom: Color,
    rimColor: Color = Color.White.copy(alpha = 0.45f)
) {
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(top, bottom),
            start = Offset(0f, 0f),
            end = Offset(d, d)
        ),
        radius = d * 0.49f,
        center = Offset(d * 0.5f, d * 0.5f)
    )
    drawCircle(
        color = rimColor,
        radius = d * 0.475f,
        center = Offset(d * 0.5f, d * 0.5f),
        style = Stroke(width = (d * 0.02f).coerceAtLeast(1f))
    )
}

private fun DrawScope.drawStudioEyes(
    d: Float,
    y: Float = 0.52f,
    dx: Float = 0.135f,
    r: Float = 0.055f,
    eyeColor: Color = Color(0xFF18181B)
) {
    val lx = d * (0.5f - dx)
    val rx = d * (0.5f + dx)
    val cy = d * y
    val rad = d * r
    drawCircle(eyeColor, rad, Offset(lx, cy))
    drawCircle(eyeColor, rad, Offset(rx, cy))
    drawCircle(Color.White, rad * 0.38f, Offset(lx - rad * 0.30f, cy - rad * 0.30f))
    drawCircle(Color.White, rad * 0.38f, Offset(rx - rad * 0.30f, cy - rad * 0.30f))
    drawCircle(Color.White.copy(alpha = 0.7f), rad * 0.18f, Offset(lx + rad * 0.32f, cy + rad * 0.32f))
    drawCircle(Color.White.copy(alpha = 0.7f), rad * 0.18f, Offset(rx + rad * 0.32f, cy + rad * 0.32f))
}

private fun DrawScope.drawBlush(d: Float, y: Float = 0.60f, dx: Float = 0.22f, color: Color = Color(0xFFFF7EA5)) {
    drawOval(
        color = color.copy(alpha = 0.55f),
        topLeft = Offset(d * (0.5f - dx - 0.06f), d * (y - 0.032f)),
        size = Size(d * 0.12f, d * 0.064f)
    )
    drawOval(
        color = color.copy(alpha = 0.55f),
        topLeft = Offset(d * (0.5f + dx - 0.06f), d * (y - 0.032f)),
        size = Size(d * 0.12f, d * 0.064f)
    )
}

private fun DrawScope.drawSmile(d: Float, y: Float = 0.63f, width: Float = 0.13f, color: Color = Color(0xFF18181B)) {
    val path = Path().apply {
        moveTo(d * (0.5f - width * 0.5f), d * y)
        quadraticTo(d * 0.5f, d * (y + 0.075f), d * (0.5f + width * 0.5f), d * y)
    }
    drawPath(path, color, style = Stroke(width = (d * 0.03f).coerceAtLeast(1.2f), cap = StrokeCap.Round))
}

private fun DrawScope.drawWSmile(d: Float, y: Float = 0.64f, color: Color = Color(0xFF27272A)) {
    val path = Path().apply {
        moveTo(d * 0.435f, d * y)
        quadraticTo(d * 0.47f, d * (y + 0.045f), d * 0.50f, d * (y + 0.005f))
        quadraticTo(d * 0.53f, d * (y + 0.045f), d * 0.565f, d * y)
    }
    drawPath(
        path,
        color,
        style = Stroke(width = (d * 0.028f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCatAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFFFE4F0), Color(0xFFFF7EB6))
    val furBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFE8D6)), 0f, d)
    val leftEar = Path().apply {
        moveTo(d * 0.22f, d * 0.47f)
        lineTo(d * 0.19f, d * 0.16f)
        lineTo(d * 0.45f, d * 0.29f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(d * 0.78f, d * 0.47f)
        lineTo(d * 0.81f, d * 0.16f)
        lineTo(d * 0.55f, d * 0.29f)
        close()
    }
    drawPath(leftEar, furBrush)
    drawPath(rightEar, furBrush)
    val leftInner = Path().apply {
        moveTo(d * 0.25f, d * 0.42f)
        lineTo(d * 0.23f, d * 0.22f)
        lineTo(d * 0.40f, d * 0.31f)
        close()
    }
    val rightInner = Path().apply {
        moveTo(d * 0.75f, d * 0.42f)
        lineTo(d * 0.77f, d * 0.22f)
        lineTo(d * 0.60f, d * 0.31f)
        close()
    }
    drawPath(leftInner, Color(0xFFFF8AB5))
    drawPath(rightInner, Color(0xFFFF8AB5))
    drawOval(furBrush, Offset(d * 0.19f, d * 0.30f), Size(d * 0.62f, d * 0.54f))
    val whiskerColor = Color(0xFFD4A383)
    val wStroke = (d * 0.021f).coerceAtLeast(1f)
    drawLine(whiskerColor, Offset(d * 0.14f, d * 0.56f), Offset(d * 0.25f, d * 0.58f), wStroke, StrokeCap.Round)
    drawLine(whiskerColor, Offset(d * 0.14f, d * 0.63f), Offset(d * 0.25f, d * 0.62f), wStroke, StrokeCap.Round)
    drawLine(whiskerColor, Offset(d * 0.86f, d * 0.56f), Offset(d * 0.75f, d * 0.58f), wStroke, StrokeCap.Round)
    drawLine(whiskerColor, Offset(d * 0.86f, d * 0.63f), Offset(d * 0.75f, d * 0.62f), wStroke, StrokeCap.Round)
    drawStudioEyes(d, y = 0.53f, r = 0.058f)
    drawBlush(d, y = 0.61f, dx = 0.23f)
    val nose = Path().apply {
        moveTo(d * 0.465f, d * 0.585f)
        lineTo(d * 0.535f, d * 0.585f)
        lineTo(d * 0.50f, d * 0.625f)
        close()
    }
    drawPath(nose, Color(0xFFFF5D8F))
    drawWSmile(d, y = 0.64f)
}

private fun DrawScope.drawPuppyAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFFEF3C7), Color(0xFFF59E0B))
    val earColor = Color(0xFF8B4A1E)
    val furBrush = Brush.verticalGradient(listOf(Color(0xFFF3C38D), Color(0xFFDC9B5B)), 0f, d)
    rotate(14f, Offset(d * 0.22f, d * 0.52f)) {
        drawOval(earColor, Offset(d * 0.10f, d * 0.32f), Size(d * 0.24f, d * 0.40f))
    }
    rotate(-14f, Offset(d * 0.78f, d * 0.52f)) {
        drawOval(earColor, Offset(d * 0.66f, d * 0.32f), Size(d * 0.24f, d * 0.40f))
    }
    drawOval(furBrush, Offset(d * 0.21f, d * 0.26f), Size(d * 0.58f, d * 0.56f))
    drawOval(Color(0xFFB46834).copy(alpha = 0.45f), Offset(d * 0.27f, d * 0.39f), Size(d * 0.22f, d * 0.20f))
    drawOval(Color(0xFFFFF7EB), Offset(d * 0.335f, d * 0.525f), Size(d * 0.33f, d * 0.25f))
    drawStudioEyes(d, y = 0.49f, dx = 0.13f, r = 0.056f)
    drawOval(Color(0xFF271710), Offset(d * 0.436f, d * 0.541f), Size(d * 0.128f, d * 0.088f))
    drawOval(Color.White.copy(alpha = 0.45f), Offset(d * 0.465f, d * 0.561f), Size(d * 0.04f, d * 0.022f))
    val tongue = Path().apply {
        moveTo(d * 0.465f, d * 0.66f)
        quadraticTo(d * 0.50f, d * 0.76f, d * 0.535f, d * 0.66f)
        close()
    }
    drawPath(tongue, Color(0xFFFF6B8B))
    drawWSmile(d, y = 0.64f, color = Color(0xFF3E2723))
}

private fun DrawScope.drawBunnyAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFEDE9FE), Color(0xFFA78BFA))
    val furBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF3EFFA)), 0f, d)
    rotate(-7f, Offset(d * 0.37f, d * 0.27f)) {
        drawOval(furBrush, Offset(d * 0.285f, d * 0.07f), Size(d * 0.17f, d * 0.40f))
        drawOval(Color(0xFFFFA3C8), Offset(d * 0.326f, d * 0.135f), Size(d * 0.088f, d * 0.27f))
    }
    rotate(7f, Offset(d * 0.63f, d * 0.27f)) {
        drawOval(furBrush, Offset(d * 0.545f, d * 0.07f), Size(d * 0.17f, d * 0.40f))
        drawOval(Color(0xFFFFA3C8), Offset(d * 0.586f, d * 0.135f), Size(d * 0.088f, d * 0.27f))
    }
    drawOval(furBrush, Offset(d * 0.21f, d * 0.35f), Size(d * 0.58f, d * 0.50f))
    drawStudioEyes(d, y = 0.57f, dx = 0.13f, r = 0.055f)
    drawBlush(d, y = 0.64f, dx = 0.22f)
    drawOval(Color(0xFFFF7AA8), Offset(d * 0.462f, d * 0.594f), Size(d * 0.076f, d * 0.052f))
    drawWSmile(d, y = 0.66f)
}

private fun DrawScope.drawFoxAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFFFEDD5), Color(0xFFFB923C))
    val furBrush = Brush.verticalGradient(listOf(Color(0xFFF97316), Color(0xFFC2410C)), 0f, d)
    val leftEar = Path().apply {
        moveTo(d * 0.21f, d * 0.46f)
        lineTo(d * 0.17f, d * 0.15f)
        lineTo(d * 0.45f, d * 0.29f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(d * 0.79f, d * 0.46f)
        lineTo(d * 0.83f, d * 0.15f)
        lineTo(d * 0.55f, d * 0.29f)
        close()
    }
    drawPath(leftEar, furBrush)
    drawPath(rightEar, furBrush)
    val leftTip = Path().apply {
        moveTo(d * 0.24f, d * 0.41f)
        lineTo(d * 0.21f, d * 0.21f)
        lineTo(d * 0.40f, d * 0.31f)
        close()
    }
    val rightTip = Path().apply {
        moveTo(d * 0.76f, d * 0.41f)
        lineTo(d * 0.79f, d * 0.21f)
        lineTo(d * 0.60f, d * 0.31f)
        close()
    }
    drawPath(leftTip, Color(0xFF271710))
    drawPath(rightTip, Color(0xFF271710))
    drawOval(furBrush, Offset(d * 0.20f, d * 0.28f), Size(d * 0.60f, d * 0.54f))
    val cheeks = Path().apply {
        moveTo(d * 0.20f, d * 0.57f)
        quadraticTo(d * 0.36f, d * 0.49f, d * 0.50f, d * 0.61f)
        quadraticTo(d * 0.64f, d * 0.49f, d * 0.80f, d * 0.57f)
        quadraticTo(d * 0.70f, d * 0.83f, d * 0.50f, d * 0.83f)
        quadraticTo(d * 0.30f, d * 0.83f, d * 0.20f, d * 0.57f)
        close()
    }
    drawPath(cheeks, Color(0xFFFFF7ED))
    drawStudioEyes(d, y = 0.52f, dx = 0.135f, r = 0.055f)
    drawOval(Color(0xFF18181B), Offset(d * 0.448f, d * 0.602f), Size(d * 0.104f, d * 0.076f))
    drawSmile(d, y = 0.69f, width = 0.11f)
}

private fun DrawScope.drawLunaHumanAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFFCE7F3), Color(0xFFC084FC))
    val hairBrush = Brush.linearGradient(listOf(Color(0xFF3B0764), Color(0xFF1E1B4B)), Offset(0f, 0f), Offset(d, d))
    drawOval(hairBrush, Offset(d * 0.17f, d * 0.17f), Size(d * 0.66f, d * 0.68f))
    val shoulders = Path().apply {
        moveTo(d * 0.22f, d * 0.92f)
        quadraticTo(d * 0.50f, d * 0.68f, d * 0.78f, d * 0.92f)
        close()
    }
    drawPath(shoulders, Color(0xFFEC4899))
    drawOval(Color(0xFFFFE0C8), Offset(d * 0.275f, d * 0.295f), Size(d * 0.45f, d * 0.47f))
    val bangs = Path().apply {
        moveTo(d * 0.26f, d * 0.44f)
        quadraticTo(d * 0.39f, d * 0.27f, d * 0.53f, d * 0.39f)
        quadraticTo(d * 0.64f, d * 0.28f, d * 0.74f, d * 0.44f)
        lineTo(d * 0.74f, d * 0.24f)
        lineTo(d * 0.26f, d * 0.24f)
        close()
    }
    drawPath(bangs, hairBrush)
    drawRoundRect(Color(0xFFF472B6), Offset(d * 0.21f, d * 0.45f), Size(d * 0.075f, d * 0.17f), CornerRadius(d * 0.038f))
    drawRoundRect(Color(0xFFF472B6), Offset(d * 0.715f, d * 0.45f), Size(d * 0.075f, d * 0.17f), CornerRadius(d * 0.038f))
    drawStudioEyes(d, y = 0.53f, dx = 0.105f, r = 0.044f)
    drawBlush(d, y = 0.60f, dx = 0.17f, color = Color(0xFFFB7185))
    drawSmile(d, y = 0.63f, width = 0.12f, color = Color(0xFF831843))
}

private fun DrawScope.drawKaiHumanAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFE0F2FE), Color(0xFF3B82F6))
    val shoulders = Path().apply {
        moveTo(d * 0.20f, d * 0.92f)
        quadraticTo(d * 0.50f, d * 0.67f, d * 0.80f, d * 0.92f)
        close()
    }
    drawPath(shoulders, Color(0xFF0F172A))
    drawOval(Color(0xFFF5C7A3), Offset(d * 0.275f, d * 0.285f), Size(d * 0.45f, d * 0.47f))
    val hair = Path().apply {
        moveTo(d * 0.24f, d * 0.41f)
        quadraticTo(d * 0.30f, d * 0.16f, d * 0.52f, d * 0.19f)
        quadraticTo(d * 0.74f, d * 0.20f, d * 0.76f, d * 0.41f)
        quadraticTo(d * 0.64f, d * 0.31f, d * 0.50f, d * 0.34f)
        quadraticTo(d * 0.36f, d * 0.31f, d * 0.24f, d * 0.41f)
        close()
    }
    drawPath(hair, Color(0xFF1E293B))
    drawArc(
        color = Color(0xFF38BDF8),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(d * 0.23f, d * 0.22f),
        size = Size(d * 0.54f, d * 0.54f),
        style = Stroke(width = (d * 0.045f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
    )
    drawRoundRect(Color(0xFF0EA5E9), Offset(d * 0.19f, d * 0.45f), Size(d * 0.09f, d * 0.18f), CornerRadius(d * 0.045f))
    drawRoundRect(Color(0xFF0EA5E9), Offset(d * 0.72f, d * 0.45f), Size(d * 0.09f, d * 0.18f), CornerRadius(d * 0.045f))
    drawStudioEyes(d, y = 0.53f, dx = 0.105f, r = 0.044f)
    drawSmile(d, y = 0.63f, width = 0.13f, color = Color(0xFF1E293B))
}

private fun DrawScope.drawNovaHumanAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFFEF08A), Color(0xFFF97316))
    val hair = Color(0xFF18181B)
    drawCircle(hair, d * 0.14f, Offset(d * 0.25f, d * 0.26f))
    drawCircle(hair, d * 0.14f, Offset(d * 0.75f, d * 0.26f))
    val shoulders = Path().apply {
        moveTo(d * 0.22f, d * 0.92f)
        quadraticTo(d * 0.50f, d * 0.68f, d * 0.78f, d * 0.92f)
        close()
    }
    drawPath(shoulders, Color(0xFF7C3AED))
    drawOval(Color(0xFFC68658), Offset(d * 0.275f, d * 0.285f), Size(d * 0.45f, d * 0.47f))
    drawArc(
        color = hair,
        startAngle = 185f,
        sweepAngle = 170f,
        useCenter = true,
        topLeft = Offset(d * 0.26f, d * 0.21f),
        size = Size(d * 0.48f, d * 0.30f)
    )
    val star = Path().apply {
        moveTo(d * 0.68f, d * 0.25f)
        lineTo(d * 0.70f, d * 0.30f)
        lineTo(d * 0.75f, d * 0.32f)
        lineTo(d * 0.70f, d * 0.34f)
        lineTo(d * 0.68f, d * 0.39f)
        lineTo(d * 0.66f, d * 0.34f)
        lineTo(d * 0.61f, d * 0.32f)
        lineTo(d * 0.66f, d * 0.30f)
        close()
    }
    drawPath(star, Color(0xFFFACC15))
    drawStudioEyes(d, y = 0.53f, dx = 0.105f, r = 0.044f)
    drawBlush(d, y = 0.60f, dx = 0.17f, color = Color(0xFFFB7185))
    drawSmile(d, y = 0.63f, width = 0.12f, color = Color(0xFF3F1D0E))
}

private fun DrawScope.drawDjHumanAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFE0E7FF), Color(0xFF4F46E5))
    val shoulders = Path().apply {
        moveTo(d * 0.20f, d * 0.92f)
        quadraticTo(d * 0.50f, d * 0.68f, d * 0.80f, d * 0.92f)
        close()
    }
    drawPath(shoulders, Color(0xFF1E1B4B))
    drawOval(Color(0xFFEBB894), Offset(d * 0.275f, d * 0.285f), Size(d * 0.45f, d * 0.47f))
    val hair = Path().apply {
        moveTo(d * 0.25f, d * 0.38f)
        quadraticTo(d * 0.35f, d * 0.16f, d * 0.56f, d * 0.20f)
        quadraticTo(d * 0.72f, d * 0.23f, d * 0.75f, d * 0.38f)
        quadraticTo(d * 0.62f, d * 0.31f, d * 0.50f, d * 0.33f)
        quadraticTo(d * 0.38f, d * 0.31f, d * 0.25f, d * 0.38f)
        close()
    }
    drawPath(hair, Color(0xFF0F172A))
    drawRoundRect(Color(0xFF09090B), Offset(d * 0.28f, d * 0.45f), Size(d * 0.20f, d * 0.125f), CornerRadius(d * 0.045f))
    drawRoundRect(Color(0xFF09090B), Offset(d * 0.52f, d * 0.45f), Size(d * 0.20f, d * 0.125f), CornerRadius(d * 0.045f))
    val glintW = (d * 0.022f).coerceAtLeast(1f)
    drawLine(Color(0xFF818CF8), Offset(d * 0.31f, d * 0.485f), Offset(d * 0.38f, d * 0.485f), glintW, StrokeCap.Round)
    drawLine(Color(0xFF818CF8), Offset(d * 0.55f, d * 0.485f), Offset(d * 0.62f, d * 0.485f), glintW, StrokeCap.Round)
    drawLine(Color(0xFF09090B), Offset(d * 0.48f, d * 0.50f), Offset(d * 0.52f, d * 0.50f), (d * 0.03f).coerceAtLeast(1f))
    drawSmile(d, y = 0.64f, width = 0.14f)
}

private fun DrawScope.drawPandaAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFD1FAE5), Color(0xFF10B981))
    val dark = Color(0xFF18181B)
    drawCircle(dark, d * 0.12f, Offset(d * 0.26f, d * 0.27f))
    drawCircle(dark, d * 0.12f, Offset(d * 0.74f, d * 0.27f))
    drawOval(Color.White, Offset(d * 0.20f, d * 0.28f), Size(d * 0.60f, d * 0.54f))
    rotate(-14f, Offset(d * 0.36f, d * 0.52f)) {
        drawOval(dark, Offset(d * 0.275f, d * 0.42f), Size(d * 0.17f, d * 0.20f))
    }
    rotate(14f, Offset(d * 0.64f, d * 0.52f)) {
        drawOval(dark, Offset(d * 0.555f, d * 0.42f), Size(d * 0.17f, d * 0.20f))
    }
    drawCircle(Color.White, d * 0.036f, Offset(d * 0.37f, d * 0.505f))
    drawCircle(Color.White, d * 0.036f, Offset(d * 0.63f, d * 0.505f))
    drawCircle(dark, d * 0.016f, Offset(d * 0.378f, d * 0.512f))
    drawCircle(dark, d * 0.016f, Offset(d * 0.622f, d * 0.512f))
    drawOval(dark, Offset(d * 0.448f, d * 0.581f), Size(d * 0.104f, d * 0.068f))
    drawBlush(d, y = 0.64f, dx = 0.22f)
    drawSmile(d, y = 0.665f, width = 0.11f)
}

private fun DrawScope.drawFrogAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFECFCCB), Color(0xFF65A30D))
    val bodyBrush = Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF22C55E)), 0f, d)
    drawCircle(bodyBrush, d * 0.145f, Offset(d * 0.32f, d * 0.31f))
    drawCircle(bodyBrush, d * 0.145f, Offset(d * 0.68f, d * 0.31f))
    drawOval(bodyBrush, Offset(d * 0.17f, d * 0.34f), Size(d * 0.66f, d * 0.48f))
    drawOval(Color(0xFFDCFCE7).copy(alpha = 0.7f), Offset(d * 0.28f, d * 0.57f), Size(d * 0.44f, d * 0.22f))
    drawCircle(Color.White, d * 0.09f, Offset(d * 0.32f, d * 0.31f))
    drawCircle(Color.White, d * 0.09f, Offset(d * 0.68f, d * 0.31f))
    drawCircle(Color(0xFF14532D), d * 0.048f, Offset(d * 0.32f, d * 0.31f))
    drawCircle(Color(0xFF14532D), d * 0.048f, Offset(d * 0.68f, d * 0.31f))
    drawCircle(Color.White, d * 0.018f, Offset(d * 0.305f, d * 0.295f))
    drawCircle(Color.White, d * 0.018f, Offset(d * 0.665f, d * 0.295f))
    drawBlush(d, y = 0.57f, dx = 0.23f)
    drawSmile(d, y = 0.59f, width = 0.24f, color = Color(0xFF14532D))
}

private fun DrawScope.drawAlienAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFF312E81), Color(0xFF0F172A), Color(0xFF6EE7B7).copy(alpha = 0.4f))
    val bodyBrush = Brush.verticalGradient(listOf(Color(0xFF6EE7B7), Color(0xFF10B981)), 0f, d)
    val strokeW = (d * 0.036f).coerceAtLeast(1.2f)
    drawLine(Color(0xFF6EE7B7), Offset(d * 0.39f, d * 0.30f), Offset(d * 0.31f, d * 0.16f), strokeW, StrokeCap.Round)
    drawLine(Color(0xFF6EE7B7), Offset(d * 0.61f, d * 0.30f), Offset(d * 0.69f, d * 0.16f), strokeW, StrokeCap.Round)
    drawCircle(Color(0xFFA7F3D0), d * 0.056f, Offset(d * 0.31f, d * 0.15f))
    drawCircle(Color(0xFFA7F3D0), d * 0.056f, Offset(d * 0.69f, d * 0.15f))
    drawOval(bodyBrush, Offset(d * 0.22f, d * 0.275f), Size(d * 0.56f, d * 0.55f))
    rotate(-12f, Offset(d * 0.37f, d * 0.52f)) {
        drawOval(Color(0xFF09090B), Offset(d * 0.28f, d * 0.446f), Size(d * 0.18f, d * 0.148f))
    }
    rotate(12f, Offset(d * 0.63f, d * 0.52f)) {
        drawOval(Color(0xFF09090B), Offset(d * 0.54f, d * 0.446f), Size(d * 0.18f, d * 0.148f))
    }
    drawCircle(Color.White, d * 0.028f, Offset(d * 0.345f, d * 0.495f))
    drawCircle(Color.White, d * 0.028f, Offset(d * 0.605f, d * 0.495f))
    drawSmile(d, y = 0.67f, width = 0.12f, color = Color(0xFF064E3B))
}

private fun DrawScope.drawRobotAvatar(d: Float) {
    drawAvatarBackdrop(d, Color(0xFFE0F2FE), Color(0xFF0284C7))
    val bodyBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFCBD5E1)), 0f, d)
    val strokeW = (d * 0.036f).coerceAtLeast(1.2f)
    drawLine(Color(0xFF475569), Offset(d * 0.50f, d * 0.29f), Offset(d * 0.50f, d * 0.16f), strokeW, StrokeCap.Round)
    drawCircle(Color(0xFFF43F5E), d * 0.055f, Offset(d * 0.50f, d * 0.15f))
    drawRoundRect(Color(0xFF64748B), Offset(d * 0.14f, d * 0.45f), Size(d * 0.07f, d * 0.16f), CornerRadius(d * 0.035f))
    drawRoundRect(Color(0xFF64748B), Offset(d * 0.79f, d * 0.45f), Size(d * 0.07f, d * 0.16f), CornerRadius(d * 0.035f))
    drawRoundRect(bodyBrush, Offset(d * 0.21f, d * 0.28f), Size(d * 0.58f, d * 0.50f), CornerRadius(d * 0.15f))
    drawRoundRect(Color(0xFF0F172A), Offset(d * 0.28f, d * 0.39f), Size(d * 0.44f, d * 0.22f), CornerRadius(d * 0.09f))
    drawCircle(Color(0xFF22D3EE), d * 0.054f, Offset(d * 0.40f, d * 0.50f))
    drawCircle(Color(0xFF22D3EE), d * 0.054f, Offset(d * 0.60f, d * 0.50f))
    drawCircle(Color.White, d * 0.019f, Offset(d * 0.385f, d * 0.485f))
    drawCircle(Color.White, d * 0.019f, Offset(d * 0.585f, d * 0.485f))
    drawRoundRect(Color(0xFF64748B), Offset(d * 0.40f, d * 0.665f), Size(d * 0.20f, d * 0.042f), CornerRadius(d * 0.021f))
}
