# مساعدي — Android project

This branch contains the Android project baseline and cloud-build setup.

## Current status
- The original Java Android source is being transferred from the user-provided archive.
- A GitHub Actions workflow will attempt a debug APK build.
- The original agent uses Gemini over the internet. It is **not yet an offline AI assistant**.
- No local model weights, native inference runtime, offline speech recognition model, or offline Arabic voice model are included yet.

## Planned offline architecture
1. Local language model runtime (GGUF), selected after device performance tests.
2. Offline speech-to-text and offline text-to-speech.
3. On-device conversation memory.
4. Permissioned Android accessibility actions.
5. Optional local image understanding, subject to device memory and performance.

## Safety
The original source can transmit screen content to Gemini. Do not enter passwords or sensitive information while using that original network-backed behavior.
