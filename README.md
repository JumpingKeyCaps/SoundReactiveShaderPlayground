# SRSP - Sound Reactive Shader Playground

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84)](#)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF)](#)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](#)
[![Graphics](https://img.shields.io/badge/Graphics-AGSL-orange)](#)
[![Audio](https://img.shields.io/badge/Audio-Media3%20%2B%20Visualizer-1DB954)](#)
[![Status](https://img.shields.io/badge/Status-Experimental-orange)](#)


**SRSP (Sound Reactive Shader Playground)** is an Android music visualizer built around native audio analysis and dynamically interchangeable AGSL shaders.

The project explores how Android's native `Visualizer` API can be used to extract real-time audio information and drive custom GPU-accelerated visual effects through Android Graphics Shading Language (AGSL).

The idea is simple: play music, analyze the sound, and let the shader do the rest.

## Overview

SRSP follows a classic music visualizer use case:

- Load and play local audio files.
- Capture real-time audio data through Android's native `Visualizer` API.
- Extract meaningful audio features from waveform and FFT data.
- Feed normalized audio parameters into an AGSL rendering pipeline.
- Switch between different visual effects without modifying the audio processing pipeline.

Rather than implementing a complex audio processing engine, SRSP relies on Android's existing audio visualization capabilities to provide a lightweight foundation for real-time shader experimentation.

## Architecture

The project separates audio processing from visual rendering.

```text
Audio File
    |
    v
Media Player
    |
    v
Android Visualizer
    |
    v
Audio Analyzer
    |
    v
Audio Features
    |
    v
Shader Uniforms
    |
    v
AGSL RuntimeShader
    |
    v
Compose Canvas
```

This separation allows audio analysis and shader rendering to evolve independently.

The audio pipeline provides a consistent set of parameters, while the rendering pipeline consumes them to produce different visual experiences.

## Audio Analysis

SRSP uses Android's native `android.media.audiofx.Visualizer` API to retrieve real-time audio information.

Two capture modes provide the foundation:

- **Waveform:** Time-domain audio samples.
- **FFT:** Frequency-domain data.

These raw values can be processed into higher-level audio features:

| Feature | Description |
|---|---|
| Bass | Low-frequency energy |
| Mid | Mid-frequency energy |
| High | High-frequency energy |
| Volume | Overall signal amplitude |
| Beat | Transient-based pulse detection |

Audio features are normalized and smoothed before being exposed to the rendering pipeline.

The goal is not to build a full DSP framework, but to provide enough meaningful information to create responsive and expressive visual effects.

## AGSL Rendering

Visual effects are implemented using Android Graphics Shading Language (AGSL) and `RuntimeShader`.

Each shader consumes a shared set of uniforms representing the current audio state.

Example uniform interface:

```agsl
uniform float2 uResolution;
uniform float uTime;

uniform float uBass;
uniform float uMid;
uniform float uHigh;
uniform float uVolume;
uniform float uBeat;
```

These parameters can influence different aspects of a visual effect:

- Bass energy can drive geometry deformation and expansion.
- Mid frequencies can control waves and oscillations.
- High frequencies can influence particles and fine details.
- Overall volume can control brightness and intensity.
- Beat detection can trigger visual pulses.
- Time provides continuous animation independently of audio activity.

## Interchangeable Shaders

One of the main goals of SRSP is to experiment with multiple visual styles using the same audio input.

Shaders share a common uniform contract, allowing the active visual effect to be replaced without changing the player, audio capture, or analysis components.

Potential visual experiments include:

- Organic fluid simulations.
- Reactive geometric patterns.
- Oscilloscope-inspired effects.
- Frequency-driven particle systems.
- Distorted gradients and procedural textures.

The rendering system is designed to keep shader-specific logic isolated from the audio pipeline.

## Technology Stack

- **Kotlin** -> Application logic.
- **Jetpack Compose** -> UI and rendering integration.
- **Media3 / ExoPlayer** -> Audio playback.
- **Android Visualizer API** -> Real-time waveform and FFT capture.
- **AGSL / RuntimeShader** -> GPU-accelerated procedural graphics.

## Project Scope

SRSP is an experimental playground focused on Android audio visualization and real-time graphics.

It is intentionally kept small and self-contained.

The primary objectives are:

- Explore the capabilities and limitations of Android's native `Visualizer` API.
- Experiment with audio-reactive AGSL shaders.
- Investigate efficient audio-to-rendering data pipelines.
- Test different procedural visual effects through a shared shader interface.

This is not intended to be a full-featured music player or a general-purpose audio processing framework.

## Requirements

- Android SDK 33 or higher for AGSL rendering.
- Android device with compatible audio visualization support.
- Local audio files accessible through Android's storage APIs.

**Note:** Android's `Visualizer` API requires the `RECORD_AUDIO` permission and depends on system audio effect support. Availability and behavior may vary across devices.

## Status

**Experimental / Work in Progress**

The initial development focuses on establishing the audio playback and capture pipeline before expanding the shader rendering system.

More visual effects and rendering experiments will be added as the project evolves.

---

**Built for experimentation. Driven by sound. Rendered with AGSL.**
