# Third-party code, models and licences

BillChill uses or plans to use the following. Each entry is updated when the component actually lands in the code.

| Component | Use in BillChill | Licence | Status |
|---|---|---|---|
| [IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) | AC protocol encoders (Daikin, Hitachi, Panasonic), ported to Kotlin in a separate module; also runs on the ESP32 demo prop | LGPL-2.1 | Planned |
| [Google ML Kit Text Recognition v2](https://developers.google.com/ml-kit/vision/text-recognition/v2) | Reading the meter, bill and AC sticker on-device | ML Kit terms of service | Planned |
| [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM) | Running the on-device language model | Apache-2.0 | Planned |
| Qwen3 1.7B or a Gemma model | On-device agent (one will be chosen by testing) | Model's own licence, recorded here once chosen | Planned |
| [whisper.cpp](https://github.com/ggml-org/whisper.cpp) | Fallback speech recognition | MIT | Fallback only |
| Android Jetpack (Compose, CameraX, Room) | App, camera and storage | Apache-2.0 | Planned |

The ported IRremoteESP8266 code stays in its own module with its original licence text and copyright notices, so it can be replaced or relinked separately from the rest of the app.
