# Vanilla AI — Smart Glasses Open-Source Integration Plan

Target branch: `Vanilla-AI`
Target repository: `belingamougoualexis-ctrl/Vanelle-IA-`

This document tracks the approved upstream projects for a careful feature-level integration into the existing Android/phone-first Vanilla AI codebase. These projects are not intended to be blindly concatenated: their platforms, dependencies, hardware assumptions, AI endpoints, and licenses must be checked and each reusable module ported behind Vanilla AI interfaces.

## Approved upstream candidates

| Project | Reusable capabilities | Integration direction |
|---|---|---|
| [OpenGlass](https://github.com/BasedHardware/OpenGlass) | Camera capture, visual Q&A, OCR/translation and glasses hardware prototype | Adapt capture/vision workflow; its original hardware and cloud/API assumptions may differ |
| [VisionClaw](https://github.com/Intent-Lab/VisionClaw) | Voice + camera assistant, streaming and agent actions | Use as reference for live multimodal session and tool orchestration |
| [AugmentOS](https://github.com/kvanlier/AugmentOS) | Glasses SDK, assistant, captions, translation and app ecosystem | Study reusable SDK/app patterns; not a drop-in Android library |
| [Geekdadmakes Smart Glasses](https://github.com/) | Smart-glasses prototype ideas | Upstream URL/repository needs confirmation before importing code |
| [Smart-AI-Glasses](https://github.com/sss098/AI-smart-glasses-assistant) | Visual Q&A and multi-model assistant workflow | Review Expo/TypeScript modules for concepts or port compatible logic |
| [Rokid AI Assistant / Horizon AI Glasses](https://github.com/Lewis-L-C/Horizon-AI-Glasses) | Android Kotlin voice-first assistant, offline ASR, vision and voice actions | Strong Android reference; port compatible Kotlin components after dependency review |
| [VisionQwen](https://github.com/tr10ne/visionqwen) | Qwen vision, camera/audio pipeline and agent backend | Adapt Qwen-compatible multimodal and tool-routing design; Meta glasses SDK is not assumed compatible |
| [Jaskier client-phone](https://github.com/) | Phone companion architecture | Exact upstream repository URL required before code import |
| [TinyAI](https://github.com/) | Lightweight local AI concepts | Exact upstream repository URL required before code import |

## Integration rules

1. Keep Vanilla AI as the host app and preserve its current UI, build setup, and existing features.
2. Implement capability adapters (camera, audio/ASR, LLM, vision, translation, tools) rather than copying entire apps over one another.
3. Prefer local inference and local-first behavior where supported; any cloud backend must be optional and clearly configured.
4. Never commit API keys, secrets, or private user data.
5. Verify each upstream license and retain required notices before porting code.
6. Add dependencies incrementally; build and test after each integration slice.
7. Record hardware compatibility separately: phone camera/mic and Raspberry Pi/glasses peripherals are not interchangeable with proprietary Meta/Rokid SDK hardware.

## Next implementation stages

- Inspect the actual Vanilla AI source tree and Gradle/build configuration.
- Map existing app interfaces to the capability adapters above.
- Port the Android Kotlin assistant/voice-action patterns first, then camera-to-vision and translation flows.
- Resolve exact source repositories for candidates with missing URLs.
- Run Gradle build and targeted tests; report only tests that actually ran.

**Status:** Branch created. This tracking document is not a claim that upstream source code has already been merged or that the APK has been built/tested.
