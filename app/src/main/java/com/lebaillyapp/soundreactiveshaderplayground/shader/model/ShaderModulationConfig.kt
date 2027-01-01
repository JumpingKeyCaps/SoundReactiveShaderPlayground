
package com.lebaillyapp.soundreactiveshaderplayground.shader.model

/**
 * Defines the complete audio-to-shader modulation configuration.
 *
 * Each mapping connects one audio source to one shader uniform
 * and applies an independently configurable modulation control.
 *
 * The configuration is immutable. Live changes are represented
 * by creating updated mapping instances in the ViewModel.
 */
data class ShaderModulationConfig(

    /** Enables or disables the complete modulation system. */
    val enabled: Boolean = true,

    /** Individual audio-to-uniform mappings. */
    val mappings: List<ShaderModulationMapping> = emptyList()
)

/**
 * Defines a connection between an audio source and a shader uniform.
 *
 * The resulting value is calculated as:
 *
 * output = sourceValue * control.value
 */
data class ShaderModulationMapping(

    /** Unique identifier for this mapping. */
    val id: String,

    /** Audio analysis source used by this mapping. */
    val source: AudioModulationSource,

    /** Name of the destination AGSL uniform. */
    val targetUniform: String,

    /** Enables or disables this individual mapping. */
    val enabled: Boolean = true,

    /** Independent control applied to the source value. */
    val control: ShaderModulationControl = ShaderModulationControl()
)

/**
 * Identifies the scalar values exposed by AudioAnalyzer.
 *
 * Signal values are normalized between 0 and 1.
 * Sampling rate is metadata, not an audio modulation signal.
 */
enum class AudioModulationSource {

    /** Overall signal amplitude. */
    AMPLITUDE,

    /** Instantaneous signal peak. */
    PEAK,

    /** Low-frequency energy. */
    LOW,

    /** Mid-frequency energy. */
    MID,

    /** High-frequency energy. */
    HIGH,

    /** Transient intensity. */
    TRANSIENT
}

/**
 * Defines the adjustable multiplier for an audio modulation mapping.
 *
 * The current value is constrained by the configured minimum
 * and maximum and can be modified dynamically by the UI.
 *
 * All values must be finite and the configured range must be valid.
 */
data class ShaderModulationControl(

    /** Minimum permitted multiplier. */
    val minValue: Float = 0f,

    /** Maximum permitted multiplier. */
    val maxValue: Float = 2f,

    /** Initial multiplier when the preset is loaded. */
    val initialValue: Float = 1f,

    /** Current live multiplier. */
    val value: Float = initialValue

) {
    init {
        require(minValue.isFinite()) {
            "Modulation minimum value must be finite."
        }

        require(maxValue.isFinite()) {
            "Modulation maximum value must be finite."
        }

        require(minValue <= maxValue) {
            "Modulation minimum value cannot exceed maximum value."
        }

        require(initialValue.isFinite() && initialValue in minValue..maxValue) {
            "Modulation initial value must be finite and within the configured range."
        }

        require(value.isFinite() && value in minValue..maxValue) {
            "Modulation current value must be finite and within the configured range."
        }
    }
}
