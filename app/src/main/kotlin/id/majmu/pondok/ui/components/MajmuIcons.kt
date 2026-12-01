package id.majmu.pondok.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

data class CategoryVisual(
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color,
)

@Composable
fun categoryVisualFor(categoryKey: String, darkTheme: Boolean = isSystemInDarkTheme()): CategoryVisual {
    return when (categoryKey) {
        "al-quran" -> CategoryVisual(
            icon = MajmuIcons.Mushaf,
            containerColor = if (darkTheme) Color(0xFF144D3B) else Color(0xFFD6EFE4),
            iconTint = if (darkTheme) Color(0xFF9BE3C7) else Color(0xFF0E5A42),
        )
        "wirid" -> CategoryVisual(
            icon = MajmuIcons.Tasbih,
            containerColor = if (darkTheme) Color(0xFF1A4B45) else Color(0xFFD7ECE9),
            iconTint = if (darkTheme) Color(0xFF95DFD6) else Color(0xFF0F5C54),
        )
        "zikir" -> CategoryVisual(
            icon = MajmuIcons.Tasbih,
            containerColor = if (darkTheme) Color(0xFF214A38) else Color(0xFFDCF0E2),
            iconTint = if (darkTheme) Color(0xFFA2E2B8) else Color(0xFF1B5E34),
        )
        "doa-salat" -> CategoryVisual(
            icon = MajmuIcons.Mihrab,
            containerColor = if (darkTheme) Color(0xFF1A4554) else Color(0xFFD8ECF4),
            iconTint = if (darkTheme) Color(0xFF9CD8EE) else Color(0xFF11556E),
        )
        "doa-waktu" -> CategoryVisual(
            icon = MajmuIcons.CrescentStar,
            containerColor = if (darkTheme) Color(0xFF2A3D59) else Color(0xFFDEE7F5),
            iconTint = if (darkTheme) Color(0xFFACC6F0) else Color(0xFF24467A),
        )
        "doa" -> CategoryVisual(
            icon = MajmuIcons.DuaHands,
            containerColor = if (darkTheme) Color(0xFF26474E) else Color(0xFFDBEBEF),
            iconTint = if (darkTheme) Color(0xFFA0D9E3) else Color(0xFF195863),
        )
        "asmaul-husna" -> CategoryVisual(
            icon = MajmuIcons.RubElHizb,
            containerColor = if (darkTheme) Color(0xFF4F3E14) else Color(0xFFF5E9C8),
            iconTint = if (darkTheme) Color(0xFFEBD08A) else Color(0xFF7B5B13),
        )
        "shalawat" -> CategoryVisual(
            icon = MajmuIcons.ShalawatStar,
            containerColor = if (darkTheme) Color(0xFF4C3921) else Color(0xFFF6E4CD),
            iconTint = if (darkTheme) Color(0xFFF0C89A) else Color(0xFF824F1B),
        )
        "maulid" -> CategoryVisual(
            icon = MajmuIcons.Mushaf,
            containerColor = if (darkTheme) Color(0xFF4A3528) else Color(0xFFF5DFD3),
            iconTint = if (darkTheme) Color(0xFFEDC2AA) else Color(0xFF7D4125),
        )
        "qasidah" -> CategoryVisual(
            icon = MajmuIcons.RubElHizb,
            containerColor = if (darkTheme) Color(0xFF463547) else Color(0xFFEDE0EF),
            iconTint = if (darkTheme) Color(0xFFE0BEE6) else Color(0xFF63396B),
        )
        "jenazah" -> CategoryVisual(
            icon = MajmuIcons.MosqueDome,
            containerColor = if (darkTheme) Color(0xFF363C40) else Color(0xFFE3E7EA),
            iconTint = if (darkTheme) Color(0xFFC3CCD1) else Color(0xFF3E4B52),
        )
        else -> CategoryVisual(
            icon = MajmuIcons.Mushaf,
            containerColor = if (darkTheme) Color(0xFF14523F) else Color(0xFFD7E8DF),
            iconTint = if (darkTheme) Color(0xFF9FD4BD) else Color(0xFF0F4C3A),
        )
    }
}

object MajmuIcons {

    /** Kitab / Mushaf terbuka */
    val Mushaf: ImageVector by lazy {
        ImageVector.Builder(
            name = "Mushaf",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2f, 6f)
                curveTo(2f, 6f, 5.5f, 4.5f, 12f, 6.5f)
                curveTo(18.5f, 4.5f, 22f, 6f, 22f, 6f)
                verticalLineTo(18.5f)
                curveTo(22f, 18.5f, 18.5f, 17f, 12f, 19f)
                curveTo(5.5f, 17f, 2f, 18.5f, 2f, 18.5f)
                close()
                moveTo(12f, 6.5f)
                verticalLineTo(19f)
                moveTo(5.5f, 9.5f)
                horizontalLineTo(9f)
                moveTo(5.5f, 13f)
                horizontalLineTo(9f)
                moveTo(15f, 9.5f)
                horizontalLineTo(18.5f)
                moveTo(15f, 13f)
                horizontalLineTo(18.5f)
            }
        }.build()
    }

    /** Tasbih melingkar */
    val Tasbih: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tasbih",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Lingkaran tasbih
                moveTo(12f, 3.5f)
                arcTo(7f, 7f, 0f, true, true, 11.9f, 3.5f)
                // Rumbai bawah
                moveTo(12f, 17.5f)
                verticalLineTo(21.5f)
                moveTo(10f, 20.5f)
                lineTo(12f, 18.5f)
                lineTo(14f, 20.5f)
            }
            // Butiran tasbih atas & samping
            listOf(12f to 3.5f, 17f to 5.6f, 19f to 10.5f, 7f to 5.6f, 5f to 10.5f).forEach { (cx, cy) ->
                path(fill = SolidColor(Color.Black)) {
                    moveTo(cx, cy - 1.3f)
                    arcTo(1.3f, 1.3f, 0f, true, true, cx - 0.01f, cy - 1.3f)
                    close()
                }
            }
        }.build()
    }

    /** Mihrab masjid */
    val Mihrab: ImageVector by lazy {
        ImageVector.Builder(
            name = "Mihrab",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 20f)
                horizontalLineTo(20f)
                moveTo(6f, 20f)
                verticalLineTo(11f)
                curveTo(6f, 7.5f, 9f, 5f, 12f, 3.5f)
                curveTo(15f, 5f, 18f, 7.5f, 18f, 11f)
                verticalLineTo(20f)
                moveTo(9.5f, 20f)
                verticalLineTo(13f)
                curveTo(9.5f, 11f, 10.7f, 9.5f, 12f, 8.8f)
                curveTo(13.3f, 9.5f, 14.5f, 11f, 14.5f, 13f)
                verticalLineTo(20f)
            }
        }.build()
    }

    /** Bulan sabit & bintang */
    val CrescentStar: ImageVector by lazy {
        ImageVector.Builder(
            name = "CrescentStar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.5f, 17.5f)
                arcTo(6.8f, 6.8f, 0f, true, true, 12.2f, 4.3f)
                arcTo(5.4f, 5.4f, 0f, false, false, 18.8f, 15.1f)
                arcTo(6.8f, 6.8f, 0f, false, true, 15.5f, 17.5f)
                close()
                // Bintang kecil
                moveTo(17.5f, 6f)
                verticalLineTo(9.5f)
                moveTo(15.75f, 7.75f)
                horizontalLineTo(19.25f)
            }
        }.build()
    }

    /** Tangan menengadah berdoa */
    val DuaHands: ImageVector by lazy {
        ImageVector.Builder(
            name = "DuaHands",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Tangan kiri
                moveTo(11f, 19f)
                verticalLineTo(11f)
                curveTo(11f, 9.5f, 9.5f, 7.5f, 7.5f, 6.5f)
                lineTo(5f, 9.5f)
                curveTo(4.2f, 10.6f, 4.4f, 12.2f, 5.5f, 13.5f)
                lineTo(8.5f, 17f)
                verticalLineTo(20f)
                // Tangan kanan
                moveTo(13f, 19f)
                verticalLineTo(11f)
                curveTo(13f, 9.5f, 14.5f, 7.5f, 16.5f, 6.5f)
                lineTo(19f, 9.5f)
                curveTo(19.8f, 10.6f, 19.6f, 12.2f, 18.5f, 13.5f)
                lineTo(15.5f, 17f)
                verticalLineTo(20f)
                // Cahaya atas
                moveTo(12f, 3.5f)
                verticalLineTo(5.5f)
            }
        }.build()
    }

    /** Rub el-Hizb (bintang segi delapan Islami) */
    val RubElHizb: ImageVector by lazy {
        ImageVector.Builder(
            name = "RubElHizb",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Persegi tegak
                moveTo(6f, 6f)
                horizontalLineTo(18f)
                verticalLineTo(18f)
                horizontalLineTo(6f)
                close()
                // Persegi miring 45 derajat
                moveTo(12f, 3.5f)
                lineTo(20.5f, 12f)
                lineTo(12f, 20.5f)
                lineTo(3.5f, 12f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 10.5f)
                close()
            }
        }.build()
    }

    /** Bintang bersinar untuk Shalawat */
    val ShalawatStar: ImageVector by lazy {
        ImageVector.Builder(
            name = "ShalawatStar",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(14.3f, 9.7f)
                lineTo(21f, 12f)
                lineTo(14.3f, 14.3f)
                lineTo(12f, 21f)
                lineTo(9.7f, 14.3f)
                lineTo(3f, 12f)
                lineTo(9.7f, 9.7f)
                close()
            }
        }.build()
    }

    /** Kubah masjid */
    val MosqueDome: ImageVector by lazy {
        ImageVector.Builder(
            name = "MosqueDome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                verticalLineTo(5.5f)
                moveTo(5.5f, 13f)
                curveTo(5.5f, 8.5f, 8.5f, 6.5f, 12f, 5.5f)
                curveTo(15.5f, 6.5f, 18.5f, 8.5f, 18.5f, 13f)
                horizontalLineTo(5.5f)
                close()
                moveTo(4f, 20f)
                horizontalLineTo(20f)
                moveTo(6.5f, 13f)
                verticalLineTo(20f)
                moveTo(17.5f, 13f)
                verticalLineTo(20f)
                moveTo(10.5f, 20f)
                verticalLineTo(16.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 13.5f, 16.5f)
                verticalLineTo(20f)
            }
        }.build()
    }
}
