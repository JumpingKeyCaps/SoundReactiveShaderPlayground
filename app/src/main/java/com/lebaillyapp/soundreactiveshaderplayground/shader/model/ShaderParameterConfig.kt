
package com.lebaillyapp.soundreactiveshaderplayground.shader.model

/**
 * Defines a user-facing parameter exposed by a shader preset.
 *
 * A parameter connects an interface control to a shader uniform
 * or modulation control.
 *
 * It contains metadata and initial values only.
 * Live parameter state is managed by the ShaderViewModel.
 */
data class ShaderParameterConfig(

    /** Unique identifier for this parameter. */
    val id: String,

    /** User-facing parameter label. */
    val label: String,

    /** Optional description displayed by the editor. */
    val description: String = "",

    /** Interface control type. */
    val type: ShaderParameterType,

    /** Initial parameter value. */
    val defaultValue: ShaderParameterValue,

    /** Optional minimum permitted value for numeric controls. */
    val minValue: Float? = null,

    /** Optional maximum permitted value for numeric controls. */
    val maxValue: Float? = null,

    /** Optional increment for numeric controls. */
    val step: Float? = null,

    /** Available options for SELECT controls. */
    val options: List<ShaderParameterOption> = emptyList(),

    /** Technical target controlled by this parameter. */
    val target: ShaderParameterTarget,

    /** Whether this parameter is enabled in the editor. */
    val isEnabled: Boolean = true

) {
    init {
        require(id.isNotBlank()) {
            "Parameter identifier cannot be blank."
        }

        require(label.isNotBlank()) {
            "Parameter label cannot be blank."
        }

        validateRange()

        when (type) {
            ShaderParameterType.SLIDER -> {
                require(defaultValue is ShaderParameterValue.FloatValue) {
                    "SLIDER parameter '$id' requires a FloatValue."
                }

                require(options.isEmpty()) {
                    "SLIDER parameter '$id' cannot define selection options."
                }

                val value = defaultValue.value

                require(value.isFinite()) {
                    "SLIDER parameter '$id' default value must be finite."
                }

                require(minValue == null || value >= minValue) {
                    "SLIDER parameter '$id' default value is below its minimum."
                }

                require(maxValue == null || value <= maxValue) {
                    "SLIDER parameter '$id' default value exceeds its maximum."
                }
            }

            ShaderParameterType.TOGGLE -> {
                require(defaultValue is ShaderParameterValue.BooleanValue) {
                    "TOGGLE parameter '$id' requires a BooleanValue."
                }

                require(minValue == null && maxValue == null && step == null) {
                    "TOGGLE parameter '$id' cannot define numeric constraints."
                }

                require(options.isEmpty()) {
                    "TOGGLE parameter '$id' cannot define selection options."
                }
            }

            ShaderParameterType.COLOR -> {
                require(defaultValue is ShaderParameterValue.ColorValue) {
                    "COLOR parameter '$id' requires a ColorValue."
                }

                require(minValue == null && maxValue == null && step == null) {
                    "COLOR parameter '$id' cannot define numeric constraints."
                }

                require(options.isEmpty()) {
                    "COLOR parameter '$id' cannot define selection options."
                }

                require(defaultValue.isValidColor()) {
                    "COLOR parameter '$id' contains invalid RGBA components."
                }
            }

            ShaderParameterType.SELECT -> {
                require(defaultValue is ShaderParameterValue.SelectionValue) {
                    "SELECT parameter '$id' requires a SelectionValue."
                }

                require(minValue == null && maxValue == null && step == null) {
                    "SELECT parameter '$id' cannot define numeric constraints."
                }

                require(options.isNotEmpty()) {
                    "SELECT parameter '$id' must define at least one option."
                }

                require(options.all { it.id.isNotBlank() && it.label.isNotBlank() }) {
                    "SELECT parameter '$id' contains an option with an empty identifier or label."
                }

                require(options.map { it.id }.distinct().size == options.size) {
                    "SELECT parameter '$id' contains duplicate option identifiers."
                }

                require(options.any { it.id == defaultValue.value }) {
                    "SELECT parameter '$id' default selection does not exist in its options."
                }

                require(options.all { it.value.isValidOptionValue() }) {
                    "SELECT parameter '$id' contains an invalid option value."
                }
            }
        }
    }

    /**
     * Validates numeric constraints shared by parameter types.
     */
    private fun validateRange() {
        require(minValue == null || minValue.isFinite()) {
            "Parameter '$id' minimum value must be finite."
        }

        require(maxValue == null || maxValue.isFinite()) {
            "Parameter '$id' maximum value must be finite."
        }

        require(minValue == null || maxValue == null || minValue <= maxValue) {
            "Parameter '$id' minimum value cannot exceed maximum value."
        }

        require(step == null || step.isFinite() && step > 0f) {
            "Parameter '$id' step must be finite and greater than zero."
        }
    }
}

/**
 * Identifies the kind of interface control used by a parameter.
 */
enum class ShaderParameterType {
    SLIDER,
    TOGGLE,
    COLOR,
    SELECT
}

/**
 * Represents a parameter value independently of its UI control.
 */
sealed interface ShaderParameterValue {

    /** Single floating-point value. */
    data class FloatValue(val value: Float) : ShaderParameterValue

    /** Boolean value. */
    data class BooleanValue(val value: Boolean) : ShaderParameterValue

    /** RGBA color components. */
    data class ColorValue(
        val red: Float,
        val green: Float,
        val blue: Float,
        val alpha: Float = 1f
    ) : ShaderParameterValue

    /** Vector containing two, three or four components. */
    data class VectorValue(
        val components: List<Float>
    ) : ShaderParameterValue

    /** Selected option identifier. */
    data class SelectionValue(val value: String) : ShaderParameterValue
}

/**
 * Defines an available option for a SELECT parameter.
 *
 * Each option associates a user-facing label with a technical value.
 */
data class ShaderParameterOption(

    /** Unique option identifier within its parameter. */
    val id: String,

    /** User-facing option label. */
    val label: String,

    /** Technical value applied when this option is selected. */
    val value: ShaderParameterValue
)

/**
 * Defines the technical destination of a user-facing parameter.
 */
sealed interface ShaderParameterTarget {

    /** Controls a shader uniform directly. */
    data class Uniform(val name: String) : ShaderParameterTarget

    /** Controls the multiplier of an audio modulation mapping. */
    data class Modulation(val mappingId: String) : ShaderParameterTarget
}

/**
 * Checks whether a color contains valid normalized RGBA components.
 */
private fun ShaderParameterValue.ColorValue.isValidColor(): Boolean =
    red.isFinite() && red in 0f..1f &&
            green.isFinite() && green in 0f..1f &&
            blue.isFinite() && blue in 0f..1f &&
            alpha.isFinite() && alpha in 0f..1f

/**
 * Checks whether a SELECT option contains a supported technical value.
 */
private fun ShaderParameterValue.isValidOptionValue(): Boolean =
    when (this) {
        is ShaderParameterValue.FloatValue -> value.isFinite()

        is ShaderParameterValue.BooleanValue -> true

        is ShaderParameterValue.ColorValue -> isValidColor()

        is ShaderParameterValue.VectorValue ->
            components.size in 2..4 && components.all { it.isFinite() }

        is ShaderParameterValue.SelectionValue -> false
    }
