
package com.lebaillyapp.soundreactiveshaderplayground.shader.model

/**
 * Defines the uniform interface exposed by an AGSL shader.
 *
 * Each uniform describes a value that can be supplied by the
 * rendering engine, the modulation system or user configuration.
 */
data class ShaderUniformConfig(

    /** AGSL uniform name, without the uniform keyword. */
    val name: String,

    /** Data type expected by the AGSL shader. */
    val type: ShaderUniformType,

    /** Initial component values supplied when the shader is initialized. */
    val defaultValue: List<Float>,

    /** Minimum permitted component values for user-adjustable uniforms. */
    val minValues: List<Float>? = null,

    /** Maximum permitted component values for user-adjustable uniforms. */
    val maxValues: List<Float>? = null,

    /** Whether this uniform can be modified by audio modulation. */
    val isModulatable: Boolean = false,

    /** Whether this uniform can be modified by the user interface. */
    val isUserAdjustable: Boolean = false

) {
    init {
        require(name.isNotBlank()) {
            "Uniform name cannot be blank."
        }

        require(defaultValue.size == type.componentCount) {
            "Uniform '$name' requires ${type.componentCount} default components."
        }

        require(defaultValue.all { it.isFinite() }) {
            "Uniform '$name' default values must be finite."
        }

        requireValidBounds(minValues, "minimum")
        requireValidBounds(maxValues, "maximum")

        if (minValues != null && maxValues != null) {
            minValues.indices.forEach { index ->
                require(minValues[index] <= maxValues[index]) {
                    "Uniform '$name' has an invalid range at component $index."
                }
            }
        }

        defaultValue.forEachIndexed { index, value ->
            val minimum = minValues?.get(index)
            val maximum = maxValues?.get(index)

            require(minimum == null || value >= minimum) {
                "Uniform '$name' default value is below its minimum at component $index."
            }

            require(maximum == null || value <= maximum) {
                "Uniform '$name' default value exceeds its maximum at component $index."
            }
        }
    }

    /**
     * Validates the size and numerical validity of an optional bound list.
     */
    private fun requireValidBounds(
        values: List<Float>?,
        boundName: String
    ) {
        if (values == null) return

        require(values.size == type.componentCount) {
            "Uniform '$name' $boundName values must contain ${type.componentCount} components."
        }

        require(values.all { it.isFinite() }) {
            "Uniform '$name' $boundName values must be finite."
        }
    }
}

/**
 * Supported AGSL uniform data types.
 *
 * Component counts describe the number of float values
 * required by each type.
 */
enum class ShaderUniformType(
    val componentCount: Int
) {
    FLOAT(1),
    FLOAT2(2),
    FLOAT3(3),
    FLOAT4(4)
}
