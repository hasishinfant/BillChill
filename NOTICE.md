# Third-party code, models and licences

BillChill uses or plans to use the following. Each entry is updated when the component actually lands in the code.

| Component | Use in BillChill | Licence | Status |
|---|---|---|---|
| [IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) | AC protocol encoders, ported to Kotlin (Hitachi AC1 so far, in the `ir` module; the brand of the test AC is York and its protocol is not identified yet) in a separate module; also runs on the ESP32 demo prop | LGPL-2.1 | In use: Hitachi AC1 encoder ported in `android/ir`, used on phones with an IR emitter; not yet tried on a real AC |
| [Google ML Kit Text Recognition v2](https://developers.google.com/ml-kit/vision/text-recognition/v2) | Reading the meter on-device | ML Kit terms of service | In use |
| [MediaPipe LLM Inference](https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference) (`tasks-genai`) | Running the optional on-device language model | Apache-2.0 | In use (optional) |
| [Qwen2.5 0.5B Instruct](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct) | Optional check on the keyword parser; the user imports the file, it is not bundled | Apache-2.0 | In use (optional) |
| [whisper.cpp](https://github.com/ggml-org/whisper.cpp) | Fallback speech recognition | MIT | Not used |
| Android Jetpack (Compose, CameraX, Room) | App and camera (Compose, CameraX); Room not used | Apache-2.0 | In use |

The ported IRremoteESP8266 code stays in its own module with its original licence text and copyright notices, so it can be replaced or relinked separately from the rest of the app.
