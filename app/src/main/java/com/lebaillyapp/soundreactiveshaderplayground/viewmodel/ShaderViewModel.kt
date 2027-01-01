package com.lebaillyapp.soundreactiveshaderplayground.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lebaillyapp.soundreactiveshaderplayground.shader.data.ShaderPresetRepository
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterConfig
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterTarget
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterType
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderParameterValue
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderPreset
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderUniformConfig
import com.lebaillyapp.soundreactiveshaderplayground.shader.model.ShaderUniformType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Represents the current shader configuration state.
 */
data class ShaderViewModelState(

    /** Available shader presets. */
    val presets: List<ShaderPreset> = emptyList(),

    /** Currently selected preset with its live configuration. */
    val selectedPreset: ShaderPreset? = null,

    /** Current user-facing parameter values indexed by parameter ID. */
    val parameterValues: Map<String, ShaderParameterValue> = emptyMap(),

    /** Current uniform component values indexed by uniform name. */
    val uniformValues: Map<String, List<Float>> = emptyMap(),

    /** Whether a repository operation is currently loading data. */
    val isLoading: Boolean = false,

    /** Optional error message exposed to the UI. */
    val errorMessage: String? = null
)

/**
 * Manages shader preset selection and live configuration.
 *
 * The ViewModel owns the current parameter, uniform and modulation
 * states while preserving the original preset configuration for reset.
 *
 * Rendering and RuntimeShader lifecycle remain outside this ViewModel.
 *
 * Available presets are loaded automatically when the ViewModel is created.
 *
 * @param repository Repository providing shader presets.
 */
class ShaderViewModel(
    private val repository: ShaderPresetRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ShaderViewModelState())
    val state: StateFlow<ShaderViewModelState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var selectionJob: Job? = null

    private var isLoadingPresets = false
    private var isSelectingPreset = false
    private var selectionRequestId = 0L

    /**
     * Original configuration of the currently selected preset.
     *
     * Live modifications never alter this reference.
     */
    private var selectedPresetTemplate: ShaderPreset? = null

    init {
        loadPresets()
    }

    /**
     * Loads available presets from the repository.
     */
    fun loadPresets() {
        if (loadJob?.isActive == true) return

        isLoadingPresets = true
        updateLoadingState()

        loadJob = viewModelScope.launch {
            try {
                val presets = repository.getPresets()

                _state.update {
                    it.copy(
                        presets = presets,
                        errorMessage = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.update {
                    it.copy(
                        errorMessage = exception.message
                            ?: "Unable to load shader presets."
                    )
                }
            } finally {
                isLoadingPresets = false
                updateLoadingState()
            }
        }
    }

    /**
     * Selects a preset and initializes its complete live configuration.
     *
     * Initial uniform values, modulation controls and parameter defaults
     * are assembled before publishing the new state.
     *
     * @param presetId Identifier of the preset to select.
     */
    fun selectPreset(presetId: String) {
        selectionJob?.cancel()

        val requestId = ++selectionRequestId

        isSelectingPreset = true
        updateLoadingState()

        selectionJob = viewModelScope.launch {
            try {
                val preset = repository.getPreset(presetId)
                    ?: throw IllegalArgumentException(
                        "Shader preset not found: $presetId"
                    )

                val initialState = buildInitialState(preset)

                currentCoroutineContext().ensureActive()

                selectedPresetTemplate = preset

                _state.update { current ->
                    current.copy(
                        selectedPreset = initialState.selectedPreset,
                        parameterValues = initialState.parameterValues,
                        uniformValues = initialState.uniformValues,
                        errorMessage = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (requestId == selectionRequestId) {
                    _state.update {
                        it.copy(
                            errorMessage = exception.message
                                ?: "Unable to select shader preset."
                        )
                    }
                }
            } finally {
                if (requestId == selectionRequestId) {
                    isSelectingPreset = false
                    updateLoadingState()
                }
            }
        }
    }

    /**
     * Updates the live multiplier of an audio modulation mapping.
     *
     * @param mappingId Identifier of the modulation mapping.
     * @param value New multiplier value.
     */
    fun updateModulationValue(
        mappingId: String,
        value: Float
    ) {
        if (!value.isFinite()) return

        updateSelectedPreset { preset ->
            preset.copy(
                modulation = preset.modulation.copy(
                    mappings = preset.modulation.mappings.map { mapping ->
                        if (mapping.id != mappingId) {
                            mapping
                        } else {
                            mapping.copy(
                                control = mapping.control.copy(
                                    value = value.coerceIn(
                                        mapping.control.minValue,
                                        mapping.control.maxValue
                                    )
                                )
                            )
                        }
                    }
                )
            )
        }
    }

    /**
     * Enables or disables an individual modulation mapping.
     *
     * @param mappingId Identifier of the modulation mapping.
     * @param enabled New enabled state.
     */
    fun setModulationEnabled(
        mappingId: String,
        enabled: Boolean
    ) {
        updateSelectedPreset { preset ->
            preset.copy(
                modulation = preset.modulation.copy(
                    mappings = preset.modulation.mappings.map { mapping ->
                        if (mapping.id == mappingId) {
                            mapping.copy(enabled = enabled)
                        } else {
                            mapping
                        }
                    }
                )
            )
        }
    }

    /**
     * Enables or disables the complete modulation system.
     *
     * @param enabled New enabled state.
     */
    fun setModulationEnabled(enabled: Boolean) {
        updateSelectedPreset { preset ->
            preset.copy(
                modulation = preset.modulation.copy(enabled = enabled)
            )
        }
    }

    /**
     * Updates a user-facing parameter and applies its destination.
     *
     * SELECT parameters resolve their selected option into its
     * associated technical value before updating the destination.
     *
     * @param parameterId Identifier of the parameter.
     * @param value New parameter value.
     */
    fun updateParameter(
        parameterId: String,
        value: ShaderParameterValue
    ) {
        _state.update { current ->
            val preset = current.selectedPreset
                ?: return@update current

            val parameter = preset.parameters.firstOrNull {
                it.id == parameterId
            } ?: return@update current

            if (!parameter.isEnabled) return@update current

            val validatedValue = validateParameterValue(parameter, value)
                ?: return@update current

            when (val target = parameter.target) {

                is ShaderParameterTarget.Modulation -> {
                    val mapping = preset.modulation.mappings.firstOrNull {
                        it.id == target.mappingId
                    } ?: return@update current

                    val floatValue = validatedValue
                            as? ShaderParameterValue.FloatValue
                        ?: return@update current

                    val effectiveValue = floatValue.value.coerceIn(
                        mapping.control.minValue,
                        mapping.control.maxValue
                    )

                    val updatedPreset = preset.copy(
                        modulation = preset.modulation.copy(
                            mappings = preset.modulation.mappings.map { currentMapping ->
                                if (currentMapping.id == target.mappingId) {
                                    currentMapping.copy(
                                        control = currentMapping.control.copy(
                                            value = effectiveValue
                                        )
                                    )
                                } else {
                                    currentMapping
                                }
                            }
                        )
                    )

                    current.copy(
                        selectedPreset = updatedPreset,
                        parameterValues = current.parameterValues +
                                (
                                        parameterId to
                                                ShaderParameterValue.FloatValue(effectiveValue)
                                        )
                    )
                }

                is ShaderParameterTarget.Uniform -> {
                    val uniform = preset.uniforms.firstOrNull {
                        it.name == target.name
                    } ?: return@update current

                    if (!uniform.isUserAdjustable) return@update current

                    val technicalValue = resolveTechnicalValue(
                        parameter = parameter,
                        value = validatedValue
                    ) ?: return@update current

                    val components = parameterValueToComponents(
                        technicalValue,
                        uniform.type
                    ) ?: return@update current

                    val validatedComponents = clampUniformComponents(
                        uniform,
                        components
                    )

                    current.copy(
                        parameterValues = current.parameterValues +
                                (parameterId to validatedValue),
                        uniformValues = current.uniformValues +
                                (target.name to validatedComponents)
                    )
                }
            }
        }
    }

    /**
     * Updates a uniform directly using its complete component list.
     *
     * Useful for FLOAT2, FLOAT3 and FLOAT4 uniforms that are not
     * represented by a scalar UI parameter.
     *
     * @param uniformName Target uniform name.
     * @param values New uniform components.
     */
    fun updateUniformValue(
        uniformName: String,
        values: List<Float>
    ) {
        if (values.any { !it.isFinite() }) return

        _state.update { current ->
            val preset = current.selectedPreset
                ?: return@update current

            val uniform = preset.uniforms.firstOrNull {
                it.name == uniformName
            } ?: return@update current

            if (!uniform.isUserAdjustable) return@update current

            if (values.size != uniform.type.componentCount) {
                return@update current
            }

            val validatedValues = clampUniformComponents(
                uniform,
                values
            )

            current.copy(
                uniformValues = current.uniformValues +
                        (uniformName to validatedValues)
            )
        }
    }

    /**
     * Restores the selected preset's original configuration.
     *
     * Resets parameter values, uniform values, modulation multipliers
     * and modulation enabled states to their original preset values.
     */
    fun resetParameters() {
        val template = selectedPresetTemplate
            ?: return

        val initialState = buildInitialState(template)

        _state.update { current ->
            current.copy(
                selectedPreset = initialState.selectedPreset,
                parameterValues = initialState.parameterValues,
                uniformValues = initialState.uniformValues
            )
        }
    }

    /**
     * Clears the currently exposed error message.
     */
    fun clearError() {
        _state.update {
            it.copy(errorMessage = null)
        }
    }

    /**
     * Updates the public loading state from active operations.
     */
    private fun updateLoadingState() {
        _state.update {
            it.copy(
                isLoading = isLoadingPresets || isSelectingPreset
            )
        }
    }

    /**
     * Builds a complete initial state from an immutable preset template.
     *
     * Parameter defaults are applied locally before the state is exposed.
     */
    private fun buildInitialState(
        preset: ShaderPreset
    ): ShaderViewModelState {

        val initialPreset = preset.copy(
            modulation = preset.modulation.copy(
                mappings = preset.modulation.mappings.map { mapping ->
                    mapping.copy(
                        control = mapping.control.copy(
                            value = mapping.control.initialValue
                        )
                    )
                }
            )
        )

        var initialState = ShaderViewModelState(
            selectedPreset = initialPreset,
            parameterValues = initialPreset.parameters.associate {
                it.id to it.defaultValue
            },
            uniformValues = buildInitialUniformValues(initialPreset)
        )

        initialPreset.parameters.forEach { parameter ->
            initialState = applyParameterToState(
                current = initialState,
                parameter = parameter,
                value = parameter.defaultValue
            )
        }

        return initialState
    }

    /**
     * Applies a parameter value to its configured destination.
     *
     * This method is used during initial preset construction and reset.
     */
    private fun applyParameterToState(
        current: ShaderViewModelState,
        parameter: ShaderParameterConfig,
        value: ShaderParameterValue
    ): ShaderViewModelState {

        val preset = current.selectedPreset
            ?: return current

        val validatedValue = validateParameterValue(parameter, value)
            ?: return current

        return when (val target = parameter.target) {

            is ShaderParameterTarget.Modulation -> {
                val mapping = preset.modulation.mappings.firstOrNull {
                    it.id == target.mappingId
                } ?: return current

                val floatValue = validatedValue
                        as? ShaderParameterValue.FloatValue
                    ?: return current

                val effectiveValue = floatValue.value.coerceIn(
                    mapping.control.minValue,
                    mapping.control.maxValue
                )

                current.copy(
                    selectedPreset = preset.copy(
                        modulation = preset.modulation.copy(
                            mappings = preset.modulation.mappings.map { currentMapping ->
                                if (currentMapping.id == target.mappingId) {
                                    currentMapping.copy(
                                        control = currentMapping.control.copy(
                                            value = effectiveValue
                                        )
                                    )
                                } else {
                                    currentMapping
                                }
                            }
                        )
                    ),
                    parameterValues = current.parameterValues +
                            (
                                    parameter.id to
                                            ShaderParameterValue.FloatValue(effectiveValue)
                                    )
                )
            }

            is ShaderParameterTarget.Uniform -> {
                val uniform = preset.uniforms.firstOrNull {
                    it.name == target.name
                } ?: return current

                val technicalValue = resolveTechnicalValue(
                    parameter = parameter,
                    value = validatedValue
                ) ?: return current

                val components = parameterValueToComponents(
                    technicalValue,
                    uniform.type
                ) ?: return current

                current.copy(
                    parameterValues = current.parameterValues +
                            (parameter.id to validatedValue),
                    uniformValues = current.uniformValues +
                            (
                                    target.name to
                                            clampUniformComponents(uniform, components)
                                    )
                )
            }
        }
    }

    /**
     * Resolves a user-facing value into its associated technical value.
     *
     * SELECT values are resolved through the parameter's option list.
     */
    private fun resolveTechnicalValue(
        parameter: ShaderParameterConfig,
        value: ShaderParameterValue
    ): ShaderParameterValue? {
        if (value !is ShaderParameterValue.SelectionValue) {
            return value
        }

        if (parameter.type != ShaderParameterType.SELECT) {
            return null
        }

        return parameter.options.firstOrNull {
            it.id == value.value
        }?.value
    }

    /**
     * Builds initial uniform values from the preset definitions.
     */
    private fun buildInitialUniformValues(
        preset: ShaderPreset
    ): Map<String, List<Float>> {
        return preset.uniforms.associate { uniform ->
            uniform.name to uniform.defaultValue
        }
    }

    /**
     * Clamps uniform components against their configured bounds.
     */
    private fun clampUniformComponents(
        uniform: ShaderUniformConfig,
        values: List<Float>
    ): List<Float> {
        return values.mapIndexed { index, value ->
            val minimum = uniform.minValues?.get(index)
                ?: Float.NEGATIVE_INFINITY

            val maximum = uniform.maxValues?.get(index)
                ?: Float.POSITIVE_INFINITY

            value.coerceIn(minimum, maximum)
        }
    }

    /**
     * Converts a supported parameter value into uniform components.
     */
    private fun parameterValueToComponents(
        value: ShaderParameterValue,
        uniformType: ShaderUniformType
    ): List<Float>? {
        return when (value) {

            is ShaderParameterValue.FloatValue -> {
                if (uniformType != ShaderUniformType.FLOAT) {
                    null
                } else {
                    listOf(value.value)
                }
            }

            is ShaderParameterValue.BooleanValue -> {
                if (uniformType != ShaderUniformType.FLOAT) {
                    null
                } else {
                    listOf(if (value.value) 1f else 0f)
                }
            }

            is ShaderParameterValue.ColorValue -> {
                if (uniformType != ShaderUniformType.FLOAT4) {
                    null
                } else {
                    listOf(
                        value.red,
                        value.green,
                        value.blue,
                        value.alpha
                    )
                }
            }

            is ShaderParameterValue.VectorValue -> {
                if (value.components.size != uniformType.componentCount) {
                    null
                } else {
                    value.components
                }
            }

            is ShaderParameterValue.SelectionValue -> null
        }
    }

    /**
     * Validates and normalizes a parameter value against its UI configuration.
     */
    private fun validateParameterValue(
        parameter: ShaderParameterConfig,
        value: ShaderParameterValue
    ): ShaderParameterValue? {
        return when (value) {

            is ShaderParameterValue.FloatValue -> {
                if (parameter.type != ShaderParameterType.SLIDER ||
                    !value.value.isFinite()
                ) {
                    return null
                }

                val minimum = parameter.minValue
                    ?: Float.NEGATIVE_INFINITY

                val maximum = parameter.maxValue
                    ?: Float.POSITIVE_INFINITY

                value.copy(
                    value = value.value.coerceIn(minimum, maximum)
                )
            }

            is ShaderParameterValue.BooleanValue -> {
                if (parameter.type == ShaderParameterType.TOGGLE) {
                    value
                } else {
                    null
                }
            }

            is ShaderParameterValue.ColorValue -> {
                if (parameter.type != ShaderParameterType.COLOR ||
                    !value.red.isFinite() ||
                    !value.green.isFinite() ||
                    !value.blue.isFinite() ||
                    !value.alpha.isFinite()
                ) {
                    return null
                }

                value.copy(
                    red = value.red.coerceIn(0f, 1f),
                    green = value.green.coerceIn(0f, 1f),
                    blue = value.blue.coerceIn(0f, 1f),
                    alpha = value.alpha.coerceIn(0f, 1f)
                )
            }

            is ShaderParameterValue.VectorValue -> null

            is ShaderParameterValue.SelectionValue -> {
                if (parameter.type != ShaderParameterType.SELECT ||
                    parameter.options.none { it.id == value.value }
                ) {
                    null
                } else {
                    value
                }
            }
        }
    }

    /**
     * Updates the selected preset without modifying unrelated state.
     */
    private inline fun updateSelectedPreset(
        transform: (ShaderPreset) -> ShaderPreset
    ) {
        _state.update { current ->
            val preset = current.selectedPreset
                ?: return@update current

            current.copy(
                selectedPreset = transform(preset)
            )
        }
    }
}