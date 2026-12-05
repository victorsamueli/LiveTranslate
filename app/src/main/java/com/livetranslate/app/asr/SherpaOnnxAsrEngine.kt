package com.livetranslate.app.asr

import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.EndpointRule
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig

data class AsrStepOutput(
    val text: String,
    val isEndpoint: Boolean
)

/**
 * Wraps Sherpa-ONNX OnlineRecognizer with tuned endpoint rules for live speech interpretation.
 */
class SherpaOnnxAsrEngine(modelFiles: AsrModelFiles) {

    private val recognizer: OnlineRecognizer
    private val stream: OnlineStream

    init {
        val transducer = OnlineTransducerModelConfig(
            encoder = modelFiles.encoder.absolutePath,
            decoder = modelFiles.decoder.absolutePath,
            joiner = modelFiles.joiner.absolutePath
        )

        val modelConfig = OnlineModelConfig(
            transducer = transducer,
            tokens = modelFiles.tokens.absolutePath,
            numThreads = 2,
            debug = false,
            provider = "cpu",
            modelType = "zipformer2"
        )

        val endpointConfig = EndpointConfig(
            rule1 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 2.4f, minUtteranceLength = 0f),
            rule2 = EndpointRule(mustContainNonSilence = true, minTrailingSilence = 1.1f, minUtteranceLength = 0f),
            rule3 = EndpointRule(mustContainNonSilence = false, minTrailingSilence = 0f, minUtteranceLength = 16.0f)
        )

        val config = OnlineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
            modelConfig = modelConfig,
            endpointConfig = endpointConfig,
            enableEndpoint = true,
            decodingMethod = "greedy_search"
        )

        recognizer = OnlineRecognizer(assetManager = null, config = config)
        stream = recognizer.createStream("")
    }

    @Synchronized
    fun acceptAudio(samples: FloatArray, sampleRate: Int = 16000): AsrStepOutput {
        stream.acceptWaveform(samples, sampleRate)
        while (recognizer.isReady(stream)) {
            recognizer.decode(stream)
        }
        val text = recognizer.getResult(stream).text.trim()
        val isEndpoint = recognizer.isEndpoint(stream)
        if (isEndpoint) {
            recognizer.reset(stream)
        }
        return AsrStepOutput(text = text, isEndpoint = isEndpoint)
    }

    @Synchronized
    fun resetStream() {
        recognizer.reset(stream)
    }

    @Synchronized
    fun release() {
        runCatching { stream.release() }
        runCatching { recognizer.release() }
    }
}
