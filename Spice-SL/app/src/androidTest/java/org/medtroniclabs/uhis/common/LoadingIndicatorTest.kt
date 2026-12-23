package org.medtroniclabs.uhis.common

import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.progressindicator.CircularProgressIndicator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class LoadingIndicatorTest {
    @Test
    fun allThreeLayoutsKeepLoaderSizeColourAndImmediateVisibility() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = ContextThemeWrapper(instrumentation.targetContext, R.style.Theme_Spice_sl_mobile)
            val inflater = LayoutInflater.from(context)
            listOf(
                R.layout.activity_landing,
                R.layout.fragment_nurse_medical_review_prescription,
                R.layout.patient_detail_dialogue,
            ).forEach { layout ->
                val root = inflater.inflate(layout, null)
                val indicator = root.findViewById<CircularProgressIndicator>(R.id.CenterProgress)
                assertTrue(indicator.isIndeterminate)
                assertEquals(View.VISIBLE, indicator.visibility)
                assertArrayEquals(intArrayOf(ContextCompat.getColor(context, R.color.medium_blue)), indicator.indicatorColor)
                assertEquals((76 * context.resources.displayMetrics.density).roundToInt(), indicator.indicatorSize)
                assertEquals(context.resources.getDimensionPixelSize(R.dimen._112sdp), indicator.layoutParams.height)
                assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, indicator.layoutParams.width)
                assertEquals(0, indicator.indicatorInset)
                indicator.measure(
                    View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(context.resources.getDimensionPixelSize(R.dimen._112sdp), View.MeasureSpec.EXACTLY),
                )
                // Separately rounded dp dimensions can differ by one physical pixel.
                assertEquals(
                    context.resources.getDimensionPixelSize(R.dimen._112sdp).toDouble(),
                    indicator.measuredHeight.toDouble(),
                    1.0,
                )
                indicator.layout(0, 0, indicator.measuredWidth, indicator.measuredHeight)
                assertEquals(indicator.indicatorSize, indicator.measuredWidth)
                val drawableBounds = requireNotNull(indicator.indeterminateDrawable).bounds
                assertEquals(indicator.indicatorSize, drawableBounds.width())
                assertEquals(indicator.indicatorSize, drawableBounds.height())
                indicator.gone()
                assertEquals(View.GONE, indicator.visibility)
                indicator.visible()
                assertEquals(View.VISIBLE, indicator.visibility)
            }
        }
    }
}
