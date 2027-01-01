
package com.lebaillyapp.soundreactiveshaderplayground.shader.model

/**
 * Defines a complete AGSL shader preset and its associated configuration.
 *
 * A preset groups the shader source, audio modulation rules,
 * uniform definitions and user-exposed parameters.
 *
 * It contains configuration data only. Shader compilation,
 * runtime updates and rendering are handled by the visualizer layer.
 */
data class ShaderPreset(

    /** Unique identifier used to reference this preset. */
    val id: String,

    /** User-facing preset name. */
    val name: String,

    /** Optional description of the visual effect. */
    val description: String = "",

    /** AGSL source code associated with this preset. */
    val source: String,

    /** Audio-to-uniform modulation configuration. */
    val modulation: ShaderModulationConfig,

    /** Uniform contract required by the shader. */
    val uniforms: List<ShaderUniformConfig> = emptyList(),

    /** Parameters exposed for user customization. */
    val parameters: List<ShaderParameterConfig> = emptyList(),

    /** Whether this preset is available for selection. */
    val isEnabled: Boolean = true
)
