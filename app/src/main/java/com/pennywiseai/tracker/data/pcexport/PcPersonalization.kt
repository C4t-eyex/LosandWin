package com.pennywiseai.tracker.data.pcexport

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import kotlinx.serialization.Serializable

/** Lo que "Enviar al PC" manda para que la web se vea como la app del usuario. */
@Serializable
data class PcCategory(
    val name: String,
    val color: String,
    val emoji: String? = null,
    val iconPath: String? = null,
    val iconSize: Float = 24f,
)

@Serializable
data class PcAppearance(
    val mode: String,
    val amoled: Boolean,
    val font: String,
    val redSpending: Boolean,
    val accentDark: String? = null,
    val accentLight: String? = null,
)

@Serializable
data class PcPersonalization(
    val categories: List<PcCategory> = emptyList(),
    /** Comercio -> clave de su logo. */
    val brands: Map<String, String> = emptyMap(),
    /** Clave del logo -> PNG en base64. */
    val logos: Map<String, String> = emptyMap(),
    val appearance: PcAppearance? = null,
    val userName: String? = null,
    /** Foto de perfil, WebP 384 px en base64. */
    val photo: String? = null,
)

/** El trazo del ícono como atributo "d" de SVG. */
fun ImageVector.toSvgPath(): String = buildString { appendNode(root) }

private fun StringBuilder.appendNode(node: VectorNode) {
    when (node) {
        is VectorGroup -> node.forEach { appendNode(it) }
        is VectorPath -> node.pathData.forEach { append(it.toSvg()) }
    }
}

private fun Boolean.flag() = if (this) 1 else 0

private fun PathNode.toSvg(): String = when (this) {
    PathNode.Close -> "Z"
    is PathNode.MoveTo -> "M$x $y"
    is PathNode.RelativeMoveTo -> "m$dx $dy"
    is PathNode.LineTo -> "L$x $y"
    is PathNode.RelativeLineTo -> "l$dx $dy"
    is PathNode.HorizontalTo -> "H$x"
    is PathNode.RelativeHorizontalTo -> "h$dx"
    is PathNode.VerticalTo -> "V$y"
    is PathNode.RelativeVerticalTo -> "v$dy"
    is PathNode.CurveTo -> "C$x1 $y1 $x2 $y2 $x3 $y3"
    is PathNode.RelativeCurveTo -> "c$dx1 $dy1 $dx2 $dy2 $dx3 $dy3"
    is PathNode.ReflectiveCurveTo -> "S$x1 $y1 $x2 $y2"
    is PathNode.RelativeReflectiveCurveTo -> "s$dx1 $dy1 $dx2 $dy2"
    is PathNode.QuadTo -> "Q$x1 $y1 $x2 $y2"
    is PathNode.RelativeQuadTo -> "q$dx1 $dy1 $dx2 $dy2"
    is PathNode.ReflectiveQuadTo -> "T$x $y"
    is PathNode.RelativeReflectiveQuadTo -> "t$dx $dy"
    is PathNode.ArcTo ->
        "A$horizontalEllipseRadius $verticalEllipseRadius $theta ${isMoreThanHalf.flag()} " +
            "${isPositiveArc.flag()} $arcStartX $arcStartY"
    is PathNode.RelativeArcTo ->
        "a$horizontalEllipseRadius $verticalEllipseRadius $theta ${isMoreThanHalf.flag()} " +
            "${isPositiveArc.flag()} $arcStartDx $arcStartDy"
}
