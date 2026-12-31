# TinyTranslate Android

Android Java/JNI bindings for [TinyTranslate](https://github.com/dkaraush/tinytranslate), built from the Rust source in this repository.

## Installation

Add Maven Central to your repositories and include:

```groovy
implementation 'io.github.soebb:tinytranslate-android:0.2.0'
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

Other per-request options include `lengthPenalty`, `maxTokensPerChunk` and `controls`. See `TranslationOptions` and `include/tinytranslate.h` for details. HTML mode is available via `html(true)`; see the advanced API below.

## Advanced native API

```java
// Worker thread; install both directions first.
try (TinyTranslate.Core core = models.openCore();
     TinyTranslate enFa = models.open(core, "en", "fa");
     TinyTranslate faEn = models.open(core, "fa", "en")) {
    enFa.setThreads(2);
    try (TinyTranslate.Stream stream = enFa.stream("Hello world", 2, 0, false)) {
        String cumulative;
        while ((cumulative = stream.next()) != null) {
            // Replace the displayed text with cumulative, not append.
        }
    }
}
```

Core is loaded once and shared by translators through Rust reference counting. The core handle may be closed after opening translators; it cannot then open new ones. The old open method remains compatible. Close streams and translators with try-with-resources. A translator allows one active stream; closing the translator closes its stream. Calls are serialized per translator. Stream results are cumulative and may change between steps; null means completion. Streaming also accepts TranslationOptions via stream(text, options), including length penalty and token budget. Stream.tokenCount() reports generated tokens while open. TinyTranslate.nativeVersion() reports the native pack format version.

For Telegram-style HTML use `new TranslationOptions.Builder().html(true).build()` with translate, or pass true to stream. The Rust codec handles supported tags, emoji and links; this is not a general HTML parser or sanitizer. For host-managed links use the upstream numeric placeholder convention, e.g. `<a href="123" />` or `<a href="123">label</a>`, and restore the corresponding URL in the host. Upstream limits each chunk to 16 standalone and 16 labeled links, and 32 emoji slots. Do not treat translated HTML as trusted web content.

`setThreads` configures the native translator; the native implementation clamps the count to 1–16 (so zero selects one thread). Set it before starting a stream. Alternatively use useNativeParallelFor(threads) to select the host-native synchronous parallel-for scheduler (1–16 workers). It creates and joins workers per call, so benchmark before using it instead of the default pool. Java callbacks are not invoked from native worker threads. Raw token-ID inference and Rust internal APIs are not part of this Java API.

## Experimental incremental translation API

The experimental `IncrementalTranslationSession` is available on the
`experimental-incremental-translation` branch. It does not change the model or reuse
encoder/decoder computation between revisions: each complete input snapshot starts a
new native stream, and a newer revision makes the older stream obsolete.

```java
IncrementalTranslationSession session = translator.incremental(
    TranslationOptions.DEFAULT,
    new IncrementalTranslationSession.Listener() {
        @Override public void onUpdate(IncrementalTranslationSession.Result result) {
            // Replace the UI text with result.text; it is cumulative.
            // result.stablePrefix is a best-effort common prefix, not a guarantee.
            // result.finalResult is true after finish(input) completes.
        }
    });

// Send the complete current input, not just the newly typed characters.
session.update("Hello");
session.update("Hello world");
session.finish("Hello world!");
// Close the session before using this translator for another request.
session.close();
```

Callbacks run on the session worker thread. Cancellation is cooperative between native
decode steps; a currently executing native step is not forcibly interrupted. The session
uses latest-input-wins semantics and does not queue every intermediate input. The
stable prefix is a heuristic derived from successive cumulative hypotheses and may
change; it is not a semantic guarantee. Close the session before closing or reusing its
translator. This API is experimental and may be revised.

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
