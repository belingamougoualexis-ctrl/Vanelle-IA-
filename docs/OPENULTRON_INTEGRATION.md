# OpenUltron conversational assistant integration — Vanilla-AI

## Requested integration
OpenUltron upstream: https://github.com/codeWithNitish01/OpenUltron

The goal is to bring the already-built conversational assistant experience into Vanilla AI / JARVIS GLASSES, not merely add a model runtime. Desired UX includes chat history, typed chat, microphone input, spoken responses, assistant settings, and its existing assistant workflows.

## Integration status
- Upstream identified and linked for review.
- This document records the integration target in the Vanilla-AI branch.
- **Not yet merged or runnable in this app.** The upstream Android project must be inspected and ported as source modules; it is not a drop-in Gradle dependency.
- No OpenUltron classes, screens, native binaries, model assets, or runtime have been copied into this commit.
- No build or device test is claimed.

## Porting checklist
1. Inspect the upstream repository's current license, Android structure, dependency versions, model/runtime licensing, and attribution requirements.
2. Port its conversation UI and state/history into the existing Jetpack Compose app, retaining the JARVIS branding and navigation.
3. Port assistant orchestration and model/runtime wiring; keep model files out of Git and offer a clear download/setup flow.
4. Connect Android speech recognition and Text-to-Speech, or port OpenUltron's supported voice pipeline if compatible.
5. Keep existing camera labeling and ML Kit translation as JARVIS tools; do not imply they are equivalent to advanced visual reasoning.
6. Add graceful no-model/no-permission/error states, privacy controls, and explicit uncertainty behavior.
7. Run Gradle assemble, unit tests, and real-device checks for latency, memory, heat, voice, and camera.

## Important
A repository link or integration plan does not mean the assistant is already embedded. This branch should only be marked integrated after the source port builds and the conversation/voice flow is tested.
