package org.medtroniclabs.uhis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R

private val SpiceBodyFont =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_bold, FontWeight.Bold),
    )

@Immutable
class SpiceTypography(
    val sectionLabel: TextStyle,
    val fieldLabel: TextStyle,
    val fieldValue: TextStyle,
    val cardTitle: TextStyle,
    val cardRow: TextStyle,
    val banner: TextStyle,
)

private fun spiceTextStyle(
    weight: FontWeight,
    size: Float,
    color: Color,
    letterSpacing: Float? = null,
    lineHeight: Float? = null,
) = TextStyle(
    fontFamily = SpiceBodyFont,
    fontWeight = weight,
    fontSize = size.sp,
    color = color,
    letterSpacing = letterSpacing?.sp ?: TextUnit.Unspecified,
    lineHeight = lineHeight?.sp ?: TextUnit.Unspecified,
)

private val LocalSpiceTypography =
    staticCompositionLocalOf<SpiceTypography> { error("SpiceTheme not provided") }

/**
 * Static styles are plain vals (allocated once). Colour-dependent styles are built once per
 * SpiceTheme composition and read through a CompositionLocal, instead of being re-created
 * (TextStyle + colorResource) in every composable that uses them.
 */
object SpiceTextStyles {
    val TopBarTitle =
        TextStyle(
            fontFamily = SpiceBodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
    val Button =
        TextStyle(
            fontFamily = SpiceBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
        )
    val SectionLabel: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.sectionLabel
    val FieldLabel: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.fieldLabel
    val FieldValue: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.fieldValue
    val CardTitle: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.cardTitle
    val CardRow: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.cardRow
    val Banner: TextStyle @Composable @ReadOnlyComposable get() = LocalSpiceTypography.current.banner
}

@Composable
fun SpiceTheme(content: @Composable () -> Unit) {
    val cobalt = colorResource(R.color.cobalt_blue)
    val white = colorResource(R.color.white)
    val accent = colorResource(R.color.ncd_accent)
    val background = colorResource(R.color.primary_medium_blue_bg)
    val input = colorResource(R.color.text_input_color)
    val error = colorResource(R.color.a_red_error)
    val sectionColor = colorResource(R.color.graph_xaxis_textcolor)
    val labelColor = colorResource(R.color.text_label_color)
    val navy = colorResource(R.color.navy_blue)

    val colorScheme =
        remember(cobalt, white, accent, background, input, error) {
            lightColorScheme(
                primary = cobalt,
                onPrimary = white,
                secondary = accent,
                background = background,
                surface = white,
                onSurface = input,
                error = error,
            )
        }
    val typography =
        remember(sectionColor, labelColor, input, navy) {
            SpiceTypography(
                sectionLabel = spiceTextStyle(FontWeight.Bold, 11.5f, sectionColor, letterSpacing = 0.6f),
                fieldLabel = spiceTextStyle(FontWeight.Medium, 12f, labelColor),
                fieldValue = spiceTextStyle(FontWeight.Normal, 13.5f, input),
                cardTitle = spiceTextStyle(FontWeight.Bold, 14f, navy),
                cardRow = spiceTextStyle(FontWeight.Normal, 11.5f, labelColor),
                banner = spiceTextStyle(FontWeight.Normal, 11.5f, navy, lineHeight = 17f),
            )
        }

    CompositionLocalProvider(LocalSpiceTypography provides typography) {
        MaterialTheme(colorScheme = colorScheme) {
            Surface(color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}
