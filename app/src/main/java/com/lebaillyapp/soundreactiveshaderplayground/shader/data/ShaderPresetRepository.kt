
package com.lebaillyapp.soundreactiveshaderplayground.shader.data

import android.content.Context
import com.lebaillyapp.soundreactiveshaderplayground.shader.catalog.ShaderPresetCatalog
import com.lebaillyapp.soundreactiveshaderplayground.shader.catalog.ShaderPresetDefinition
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterTarget
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterType
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterValue
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderPreset
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderUniformType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Provides access to available AGSL shader presets.
 *
 * The repository owns preset discovery, source loading and
 * configuration validation.
 *
 * It does not manage selection, rendering or live shader state.
 */
interface ShaderPresetRepository {

    /**
     * Returns all available shader presets.
     */
    suspend fun getPresets(): List<ShaderPreset>

    /**
     * Returns a preset matching the requested identifier.
     *
     * @param presetId Unique preset identifier.
     * @return The matching preset, or null if not found or disabled.
     */
    suspend fun getPreset(presetId: String): ShaderPreset?
}

/**
 * Loads AGSL shader presets from Android raw resources.
 *
 * Preset definitions are injected through the constructor.
 * Shader source code is loaded from the associated resource.
 *
 * Loaded presets are cached for the lifetime of this repository.
 *
 * @param context Application context used to access resources.
 * @param catalog Preset definitions available to this repository.
 */
class ResourceShaderPresetRepository(
    context: Context,
    catalog: List<ShaderPresetDefinition> = ShaderPresetCatalog.presets
) : ShaderPresetRepository {

    private val resources = context.applicationContext.resources

    private val definitions = catalog.toList()

    private val cache = mutableMapOf<String, ShaderPreset>()

    private val cacheMutex = Mutex()

    init {
        require(definitions.map { it.id }.distinct().size == definitions.size) {
            "Shader catalog contains duplicate preset identifiers."
        }

        require(definitions.all { it.id.isNotBlank() }) {
            "Shader catalog contains an empty preset identifier."
        }
    }

    /**
     * Returns all enabled presets registered in the injected catalog.
     *
     * @return Loaded and validated enabled presets.
     */
    override suspend fun getPresets(): List<ShaderPreset> =
        withContext(Dispatchers.IO) {
            cacheMutex.withLock {
                definitions
                    .filter { it.isEnabled }
                    .map { definition ->
                        loadPreset(definition)
                    }
            }
        }

    /**
     * Finds and loads a preset by its identifier.
     *
     * @param presetId Unique preset identifier.
     * @return The matching preset, or null if unavailable.
     */
    override suspend fun getPreset(presetId: String): ShaderPreset? =
        withContext(Dispatchers.IO) {
            cacheMutex.withLock {
                val definition = definitions.firstOrNull {
                    it.id == presetId && it.isEnabled
                } ?: return@withLock null

                loadPreset(definition)
            }
        }

    /**
     * Returns a cached preset or loads and validates it.
     */
    private fun loadPreset(
        definition: ShaderPresetDefinition
    ): ShaderPreset {
        return cache.getOrPut(definition.id) {
            definition.toShaderPreset().also(::validatePreset)
        }
    }

    /**
     * Converts a catalog definition into a complete shader preset.
     */
    private fun ShaderPresetDefinition.toShaderPreset(): ShaderPreset {
        return ShaderPreset(
            id = id,
            name = name,
            description = description,
            source = loadShaderSource(sourceResourceId),
            modulation = modulation,
            uniforms = uniforms,
            parameters = parameters,
            isEnabled = isEnabled
        )
    }

    /**
     * Reads an AGSL source from a raw resource.
     *
     * @param resourceId Android raw resource identifier.
     * @return Complete shader source.
     */
    private fun loadShaderSource(resourceId: Int): String {
        return resources.openRawResource(resourceId)
            .bufferedReader()
            .use { it.readText() }
            .also { source ->
                require(source.isNotBlank()) {
                    "Shader resource $resourceId contains an empty source."
                }
            }
    }

    /**
     * Validates references and compatibility between preset configurations.
     *
     * @param preset Complete preset to validate.
     * @throws IllegalArgumentException If a configuration is inconsistent.
     */
    private fun validatePreset(preset: ShaderPreset) {

        require(preset.id.isNotBlank()) {
            "Shader preset identifier cannot be blank."
        }

        require(preset.name.isNotBlank()) {
            "Shader preset name cannot be blank."
        }

        require(preset.uniforms.map { it.name }.distinct().size == preset.uniforms.size) {
            "Preset '${preset.id}' contains duplicate uniform names."
        }

        require(preset.modulation.mappings.map { it.id }.distinct().size ==
                preset.modulation.mappings.size) {
            "Preset '${preset.id}' contains duplicate modulation mapping identifiers."
        }

        require(preset.parameters.map { it.id }.distinct().size ==
                preset.parameters.size) {
            "Preset '${preset.id}' contains duplicate parameter identifiers."
        }

        val uniformsByName = preset.uniforms.associateBy { it.name }

        val mappingsById = preset.modulation.mappings.associateBy { it.id }

        preset.modulation.mappings.forEach { mapping ->
            val uniform = uniformsByName[mapping.targetUniform]
                ?: throw IllegalArgumentException(
                    "Mapping '${mapping.id}' references unknown uniform '${mapping.targetUniform}'."
                )

            require(uniform.isModulatable) {
                "Uniform '${uniform.name}' is not configured for audio modulation."
            }

            require(uniform.type == ShaderUniformType.FLOAT) {
                "Audio mapping '${mapping.id}' requires a FLOAT uniform."
            }
        }

        preset.parameters.forEach { parameter ->

            when (val target = parameter.target) {

                is ShaderParameterTarget.Uniform -> {
                    val uniform = uniformsByName[target.name]
                        ?: throw IllegalArgumentException(
                            "Parameter '${parameter.id}' references unknown uniform '${target.name}'."
                        )

                    require(uniform.isUserAdjustable) {
                        "Uniform '${uniform.name}' is not configured for user adjustment."
                    }

                    validateUniformParameter(parameter, uniform.type)
                }

                is ShaderParameterTarget.Modulation -> {
                    val mapping = mappingsById[target.mappingId]
                        ?: throw IllegalArgumentException(
                            "Parameter '${parameter.id}' references unknown modulation mapping '${target.mappingId}'."
                        )

                    require(parameter.type == ShaderParameterType.SLIDER) {
                        "Modulation parameter '${parameter.id}' must use SLIDER."
                    }

                    require(parameter.defaultValue is ShaderParameterValue.FloatValue) {
                        "Modulation parameter '${parameter.id}' requires a FloatValue."
                    }

                    require(
                        parameter.minValue == null ||
                                parameter.minValue >= mapping.control.minValue
                    ) {
                        "Parameter '${parameter.id}' minimum is outside its mapping control range."
                    }

                    require(
                        parameter.maxValue == null ||
                                parameter.maxValue <= mapping.control.maxValue
                    ) {
                        "Parameter '${parameter.id}' maximum is outside its mapping control range."
                    }

                    val default = (parameter.defaultValue as ShaderParameterValue.FloatValue).value

                    require(default in mapping.control.minValue..mapping.control.maxValue) {
                        "Parameter '${parameter.id}' default value is outside its mapping control range."
                    }
                }
            }
        }
    }

    /**
     * Validates that a parameter value can be applied to its target uniform.
     */
    private fun validateUniformParameter(
        parameter: com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterConfig,
        uniformType: ShaderUniformType
    ) {
        fun isCompatible(value: ShaderParameterValue): Boolean =
            when (value) {
                is ShaderParameterValue.FloatValue ->
                    uniformType == ShaderUniformType.FLOAT

                is ShaderParameterValue.BooleanValue ->
                    uniformType == ShaderUniformType.FLOAT

                is ShaderParameterValue.ColorValue ->
                    uniformType == ShaderUniformType.FLOAT4

                is ShaderParameterValue.VectorValue ->
                    when (uniformType) {
                        ShaderUniformType.FLOAT2 -> value.components.size == 2
                        ShaderUniformType.FLOAT3 -> value.components.size == 3
                        ShaderUniformType.FLOAT4 -> value.components.size == 4
                        ShaderUniformType.FLOAT -> false
                    }

                is ShaderParameterValue.SelectionValue -> false
            }

        if (parameter.defaultValue is ShaderParameterValue.SelectionValue) {
            val options = parameter.options

            require(options.all { isCompatible(it.value) }) {
                "Parameter '${parameter.id}' contains an option incompatible with uniform type $uniformType."
            }
        } else {
            require(isCompatible(parameter.defaultValue)) {
                "Parameter '${parameter.id}' is incompatible with uniform type $uniformType."
            }
        }
    }
}
