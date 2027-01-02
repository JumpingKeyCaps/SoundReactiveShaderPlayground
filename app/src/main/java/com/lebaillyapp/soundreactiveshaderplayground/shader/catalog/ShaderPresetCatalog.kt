package com.lebaillyapp.soundreactiveshaderplayground.shader.catalog

import com.lebaillyapp.soundreactiveshaderplayground.R
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderModulationConfig
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterConfig
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderUniformConfig


/**
 * Defines the metadata and resource reference of an available shader preset.
 */
data class ShaderPresetDefinition(

    /** Unique preset identifier. */
    val id: String,

    /** User-facing preset name. */
    val name: String,

    /** Preset description. */
    val description: String,

    /** Android raw resource containing the AGSL source. */
    val sourceResourceId: Int,

    /** Audio modulation configuration. */
    val modulation: ShaderModulationConfig = ShaderModulationConfig(),

    /** Uniform interface exposed by the shader. */
    val uniforms: List<ShaderUniformConfig> = emptyList(),

    /** User-facing customizable parameters. */
    val parameters: List<ShaderParameterConfig> = emptyList(),

    /** Whether the preset is available for selection. */
    val isEnabled: Boolean = true
)

/**
 * Central registry of available shader presets.
 *
 * Add new presets here when introducing new AGSL resources.
 */
object ShaderPresetCatalog {

    /** Registered shader preset definitions. */
    val presets: List<ShaderPresetDefinition> = listOf(

        //--> DEBUG SHADER
        ShaderPresetDefinition(
            id = "debug_color",
            name = "Debug Color",
            description = "Basic solid-color shader used to validate AGSL rendering.",
            sourceResourceId = R.raw.shader_debug_color
        ),

        //--> DEBUG SYSTEM UNIFORM (uResolution,utime,...)
        ShaderPresetDefinition(
            id = "system_uniforms",
            name = "System Uniforms",
            description = "Diagnostic shader used to validate system uniform updates.",
            sourceResourceId = R.raw.shader_system_uniforms
        ),

        //--> DEBUG AUDIO UNIFORMS
        ShaderPresetDefinition(
            id = "audio_uniforms",
            name = "Audio Uniforms",
            description = "Diagnostic shader used to validate audio uniform updates.",
            sourceResourceId = R.raw.shader_audio_uniforms
        )




    )

    /**
     * Finds a preset definition by its identifier.
     *
     * @param presetId Unique preset identifier.
     * @return Matching definition, or null if not found.
     */
    fun findById(presetId: String): ShaderPresetDefinition? {
        return presets.firstOrNull { it.id == presetId }
    }
}