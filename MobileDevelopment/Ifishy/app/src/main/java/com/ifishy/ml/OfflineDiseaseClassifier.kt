package com.ifishy.ml

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineDiseaseClassifier @Inject constructor(
    @ApplicationContext private val context: Context
) {

    data class Prediction(
        val classIndex: Int,
        val confidencePercent: Float
    )

    private val interpreter: Interpreter by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        createInterpreter()
    }

    @Synchronized
    fun classify(bitmap: Bitmap): Prediction {
        val inputBitmap = if (bitmap.width == INPUT_SIZE && bitmap.height == INPUT_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        }

        try {
            val inputBuffer = ByteBuffer.allocateDirect(
                INPUT_SIZE * INPUT_SIZE * INPUT_CHANNELS * Float.SIZE_BYTES
            ).order(ByteOrder.nativeOrder())

            val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
            inputBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
            for (pixel in pixels) {
                inputBuffer.putFloat(((pixel shr 16) and 0xFF) / 255f)
                inputBuffer.putFloat(((pixel shr 8) and 0xFF) / 255f)
                inputBuffer.putFloat((pixel and 0xFF) / 255f)
            }
            inputBuffer.rewind()

            val output = Array(1) { FloatArray(DiseaseCatalog.entries.size) }
            interpreter.run(inputBuffer, output)

            val probabilities = output[0]
            var bestIndex = 0
            var bestProbability = probabilities[0]
            for (index in 1 until probabilities.size) {
                if (probabilities[index] > bestProbability) {
                    bestProbability = probabilities[index]
                    bestIndex = index
                }
            }
            check(bestProbability.isFinite()) { "Model returned a non-finite probability" }
            return Prediction(
                classIndex = bestIndex,
                confidencePercent = (bestProbability * 100f).coerceIn(0f, 100f)
            )
        } finally {
            if (inputBitmap !== bitmap) {
                inputBitmap.recycle()
            }
        }
    }

    private fun createInterpreter(): Interpreter {
        val modelBuffer = loadModelBuffer()
        val options = Interpreter.Options().apply {
            setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
        }
        val created = Interpreter(modelBuffer, options)
        try {
            val inputTensor = created.getInputTensor(0)
            val outputTensor = created.getOutputTensor(0)
            val inputShape = inputTensor.shape()
            val outputShape = outputTensor.shape()
            require(
                inputShape.contentEquals(
                    intArrayOf(1, INPUT_SIZE, INPUT_SIZE, INPUT_CHANNELS)
                )
            ) { "Unexpected model input shape: ${inputShape.contentToString()}" }
            require(inputTensor.dataType() == DataType.FLOAT32) {
                "Unexpected model input type: ${inputTensor.dataType()}"
            }
            require(
                outputShape.size == 2 &&
                    outputShape[0] == 1 &&
                    outputShape[1] == DiseaseCatalog.entries.size
            ) { "Unexpected model output shape: ${outputShape.contentToString()}" }
            require(outputTensor.dataType() == DataType.FLOAT32) {
                "Unexpected model output type: ${outputTensor.dataType()}"
            }
        } catch (e: Exception) {
            created.close()
            throw e
        }
        return created
    }

    private fun loadModelBuffer(): ByteBuffer {
        val modelBytes = context.assets.open(MODEL_ASSET).use { it.readBytes() }
        return ByteBuffer.allocateDirect(modelBytes.size)
            .order(ByteOrder.nativeOrder())
            .apply {
                put(modelBytes)
                rewind()
            }
    }

    companion object {
        const val MODEL_ASSET = "ifishy_disease_model.tflite"
        const val INPUT_SIZE = 224
        const val INPUT_CHANNELS = 3
    }
}
