package com.umaimafawad711.fitnessposecoach.pose

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PoseEstimatorTest {

    // The constructor validates the model: input tensor type and the [1,1,17,3] output shape.
    // A wrong or missing movenet_lightning.tflite makes it throw, so this fails loudly.
    @Test
    fun modelLoads_withExpectedTensorShapes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PoseEstimator(context).close()
    }
}