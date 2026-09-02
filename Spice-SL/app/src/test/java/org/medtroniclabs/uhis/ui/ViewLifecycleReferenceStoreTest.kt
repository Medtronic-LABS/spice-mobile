package org.medtroniclabs.uhis.ui

import android.view.View
import androidx.viewbinding.ViewBinding
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class ViewLifecycleReferenceStoreTest {
    @Test
    fun repeatedViewRecreation_releasesEveryDestroyedBinding() {
        val delegate = ClearOnDestroyView<FakeBinding>()
        var binding by delegate

        repeat(1_000) {
            val current = FakeBinding()
            binding = current
            assertSame(current, binding)

            delegate.clear()

            assertThrows(IllegalStateException::class.java) { binding }
        }
    }

    private class FakeBinding : ViewBinding {
        override fun getRoot(): View = error("Root is not needed by this test")
    }
}
