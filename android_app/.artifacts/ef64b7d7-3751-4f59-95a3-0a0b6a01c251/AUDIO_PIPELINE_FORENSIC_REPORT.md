# AUDIO_PIPELINE_FORENSIC_REPORT.md

## 1. Objectives & Source-Code Evidence

### 1.1 Does LiveGuardService use Android SpeechRecognizer directly?
- **Evidence:** Yes. In `LiveGuardService.kt` (lines 215–218):
  ```kotlin
  speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
      setRecognitionListener(recognitionListener)
  }
  ```
- **Status:** VERIFIED

### 1.2 Does the application independently create an AudioRecord instance?
- **Evidence:** No. There is zero usage of `AudioRecord` anywhere in the codebase.
- **Status:** NOT_IMPLEMENTED

### 1.3 Which component actually acquires microphone audio?
- **Evidence:** The system-managed Android Speech Recognition service (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`), acquired implicitly via `SpeechRecognizer.startListening()`.
- **Status:** VERIFIED

### 1.4 What audio session ID is passed to AudioPreprocessor?
- **Evidence:** None. `AudioPreprocessor.kt` defines `applyAudioEffects(audioSessionId: Int)`, but **it is never invoked** anywhere in `LiveGuardService.kt` or across the entire codebase.
- **Status:** FAILED / DISCONNECTED

### 1.5 Is the preprocessed audio actually passed into the ASR engine?
- **Evidence:** No. Because `AudioPreprocessor` is never called, `SpeechRecognizer` receives raw system-managed microphone audio directly.
- **Status:** FAILED

### 1.6 Architectural Contradictions & Conclusions
- **Contradiction:** Previous documentation claimed that `AudioPreprocessor` applies noise suppression and echo cancellation to the audio pipeline before ASR. Code inspection proves `AudioPreprocessor` is dead/unconnected code.
- **Physical-Device Requirement:** Must verify whether `SpeechRecognizer` on target OEMs captures speakerphone audio reliably without custom DSP integration.
