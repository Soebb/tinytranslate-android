# TinyTranslate Android

Android Java/JNI bindings for [TinyTranslate](https://github.com/dkaraush/tinytranslate), built from the Rust source in this repository.

## Installation

Add Maven Central to your repositories and include:

```groovy
implementation 'io.github.soebb:tinytranslate-android:0.1.0'
```

Requires Android 6.0 (API 23) or newer. Supported ABIs: arm64-v8a, armeabi-v7a and x86_64.

## Usage

Models are downloaded separately, on demand. Run downloads and translation on a worker thread.

```java
import org.soebb.tinytranslate.ModelManager;
import org.soebb.tinytranslate.TinyTranslate;

ModelManager models = new ModelManager(context);
String source = "en", target = "fa";
if (!models.isInstalled(source, target)) {
    models.download(source, target, (file, percent) -> {
        // Progress on worker thread; -1 if unknown.
    });
}
try (TinyTranslate translator = models.open(source, target)) {
    String result = translator.translate("Hello world", 2, 0);
}
```

`ModelManager.supportedLanguages()` lists supported tags. Close translators before deleting packs. Use `installedBytes()`, `deleteLanguage()` and `deleteCore()` to manage storage. A `CancellationToken` can cancel a download cooperatively.

### Translation speed and quality

The beam size controls the speed/quality trade-off. It is not a time or rate setting.

- `1`: greedy decoding, generally fastest.
- `2`: faster beam search than the default; useful on slower devices.
- `4`: default beam size.
- `3–8`: larger beams generally require more computation; quality gains are not guaranteed. `0` selects the default.

```java
import org.soebb.tinytranslate.TranslationOptions;

TranslationOptions options = new TranslationOptions.Builder()
    .beamSize(2)
    .build();
String result = translator.translate("Hello world", options);
```

Other per-request options include `lengthPenalty`, `maxTokensPerChunk` and `controls`. See `TranslationOptions` and `include/tinytranslate.h` for details. The Android wrapper currently supports plain text.

## Use the source module

Alternatively, clone this repository alongside your Android project and build the native libraries first. On Linux, macOS or WSL, install Rust (rustup), Android NDK 27.2.12479018 and set `ANDROID_NDK_HOME` to the NDK directory, then run from the cloned repository:

```bash
bash scripts/build-android-native.sh
```

In the consuming project's `settings.gradle.kts`:

```kotlin
include(":tinytranslate-android")
project(":tinytranslate-android").projectDir =
    file("../tinytranslate-android/android/bridge")
```

In the app's `build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":tinytranslate-android"))
}
```

The host project needs the Android library Gradle plugin, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1. The native build script produces static libraries for arm64-v8a, armeabi-v7a and x86_64. Model files are still downloaded separately. The source module is an alternative to Maven Central, not an additional dependency.

The **Source module smoke test** workflow builds the native libraries and sample using the local module. The default sample continues to use Maven Central.

## Build and publish

- **Android library** builds the Rust native libraries and AAR on pushes to `android-library`. Run manually to create a GitHub Release; enable `publish_central` and provide a new version to upload a signed deployment for approval in the Central Portal.
- **Maven Central smoke test** builds the sample using the published dependency. Run manually from Actions.

The build uses JDK 17, Gradle 8.9, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1. See the workflows for build commands.



The sample is in `android/sample`; the source library is in `android/bridge`. Model files are not bundled in the AAR.

## License

[Apache License 2.0](LICENSE).
