# Third-party code, models and licences

BillChill uses or plans to use the following. Each entry is updated when the component actually lands in the code.

| Component | Use in BillChill | Licence | Status |
|---|---|---|---|
| [IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) | AC protocol encoders, ported to Kotlin (Hitachi AC1 so far, in the `ir` module; the brand of the test AC is York and its protocol is not identified yet) in a separate module; also runs on the ESP32 demo prop | LGPL-2.1 | Planned for the Final round (real IR) |
| [Google ML Kit Text Recognition v2](https://developers.google.com/ml-kit/vision/text-recognition/v2) | Reading the meter on-device | ML Kit terms of service | In use |
| [LiteRT-LM](https://github.com/google-ai-edge/LiteRT-LM) | Running the on-device language model | Apache-2.0 | Not yet used |
| Qwen3 1.7B or a Gemma model | On-device agent (one will be chosen by testing) | Model's own licence, recorded here once chosen | Not yet used |
| [whisper.cpp](https://github.com/ggml-org/whisper.cpp) | Fallback speech recognition | MIT | Not used |
| Android Jetpack (Compose, CameraX, Room) | App and camera (Compose, CameraX); Room not used | Apache-2.0 | In use |

The ported IRremoteESP8266 code stays in its own module with its original licence text and copyright notices, so it can be replaced or relinked separately from the rest of the app.
