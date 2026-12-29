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

For per-request options, use `TranslationOptions.Builder`. See `include/tinytranslate.h` for native controls. The Android wrapper currently supports plain text.

## Build and publish

- **Android library** builds the Rust native libraries and AAR on pushes to `master`. Run manually to create a GitHub Release; enable `publish_central` and provide a new version to upload a signed deployment for approval in the Central Portal.
- **Maven Central smoke test** builds the sample using the published dependency. Run manually from Actions.

The build uses JDK 17, Gradle 8.9, Android SDK 35, NDK 27.2.12479018 and CMake 3.22.1. See the workflows for build commands.

Publishing requires the repository secrets `CENTRAL_USERNAME`, `CENTRAL_PASSWORD`, `SIGNING_KEY` and `SIGNING_PASSWORD`. Published versions cannot be overwritten.

The sample is in `android/sample`; the source library is in `android/bridge`. Model files are not bundled in the AAR.

## License

[Apache License 2.0](LICENSE).
