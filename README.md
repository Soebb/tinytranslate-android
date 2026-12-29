> In early development.

# tinytranslate

**tinytranslate** is a lightweight quantized model with swappable language packs for competitive on-device translation between 82 languages on mobile, desktop and web.

**Live Web Demo**: https://dkaraush.github.io/tinytranslate/web/

**Benchmark**: https://dkaraush.github.io/tinytranslate/benchmark.html

<img src="benchmark.svg" width="1150">

### Features

- **Small modular size**: model is divided into 5 parts for each **s**ou**rc**e -> **d**e**st**ination language pair translation. This allows downloading only 45 MiB for first translation, and downloading only 10 MiB for each new source language.
> [src emb, ~3.2MiB], [src encoder, ~6.7MiB] -> [core, 24MiB] -> [dst decoder, ~7.1MiB], [dst emb, ~3.2MiB]

<img src="sizes.svg" width="1150">

- While other on-device models, such as Bergamot, usually require downloading two full language models and translating through English.
- **On-Device Inference**: fitted to be run locally on desktop, mobile and even web.
- **Stable HTML tags support**: model supports natively `<b>`,`<i>`,`<u>`,`<s>`,`<spoiler>`,`<blockquote>`,`<a>`,`<code>`,`<pre>`, `<emoji>`, each as one token. Links and emojis are normalized into `<a0>`-`<a15>`, `<e0>`-`<e31>` so model doesn't need to pass link or emoji through translation and only puts them in the right place. Emoji tags can be also useful for general masking text that shouldn't be translated.
- **Gender of speaker and listener**: model supports passing gender of first and second person pronouns (`I` and `you`)

### License

tinytranslate, including the model files in `models/`, is licensed under the [Apache License 2.0](LICENSE).

### Attribution

Models and datasets used throughout training:

- [Tencent Hy-MT3](https://huggingface.co/tencent/Hy-MT3-30B-A3B-FP8), [Qwen3.8](https://huggingface.co/Qwen/Qwen3.8-27B-FP8)
- [FineWeb](https://huggingface.co/datasets/HuggingFaceFW/fineweb), [FineWeb2](https://huggingface.co/datasets/HuggingFaceFW/fineweb-2), [HPLT](https://huggingface.co/datasets/HPLT/HPLT2.0_cleaned), [Wikipedia](https://huggingface.co/datasets/wikimedia/wikipedia)
- [Aya](https://huggingface.co/datasets/CohereForAI/aya_dataset), [OpenAssistant](https://huggingface.co/datasets/OpenAssistant/oasst2)

## Android library (experimental)

The `android-library` branch adds a Java/JNI wrapper around the existing Rust C API. GitHub Actions builds an AAR for arm64-v8a, armeabi-v7a and x86_64 (minSdk 23). Download the AAR from the workflow's GitHub Release. Models are not bundled in the AAR.

### Maven Central

The published coordinates are `io.github.soebb:tinytranslate-android:0.1.0`.
After publication, add `mavenCentral()` to dependency repositories and:

```groovy
implementation 'io.github.soebb:tinytranslate-android:0.1.0'
```

Java and Kotlin Android apps use the same AAR. Alternatively, use the AAR from Releases.

### Publishing to Central

Register the GitHub account Soebb at https://central.sonatype.com/ and verify
the `io.github.soebb` namespace. Generate a Central Portal user token and a
GPG signing key; publish the public key to a supported keyserver. Configure
these repository Actions secrets (never commit credentials):

- `CENTRAL_USERNAME` and `CENTRAL_PASSWORD`: Portal user token pair.
- `SIGNING_KEY`: ASCII-armored private GPG key.
- `SIGNING_PASSWORD`: key passphrase, if set.

The Android library workflow builds on pushes without uploading to Central.
For a release, manually dispatch the workflow on this branch with
`publish_central=true` and a new version such as `0.1.0`. It uploads a signed
deployment for manual approval. Review validation in the Central Portal and
publish there. Published versions cannot be overwritten. The workflow also
continues to publish the AAR to GitHub Releases. Maven Central availability
must be checked after approval.

### Usage

Copy `bridge-release.aar` into your app's `libs/` directory and add `implementation(files("libs/bridge-release.aar"))`. Models are not bundled or downloaded automatically. The application chooses which language pair to install. The AAR declares INTERNET permission for optional downloads.

On a worker thread:

```java
import org.soebb.tinytranslate.ModelManager;
import org.soebb.tinytranslate.TinyTranslate;

ModelManager models = new ModelManager(context);
String source = "en", target = "fa"; // example only
if (!models.isInstalled(source, target)) {
    models.download(source, target, (file, percent) -> {
        // Worker thread; percent is -1 if unknown.
    });
}
try (TinyTranslate translator = models.open(source, target)) {
    String result = translator.translate("Hello world", 2, 0);
}
```

`ModelManager.supportedLanguages()` returns supported tags and aliases from the model catalog. Tags are case-insensitive. Only the core and the packs needed for the requested direction are downloaded. The default directory is the app's private `files/tinytranslate/models`; use `new ModelManager(File)` for a custom directory. Existing nonempty files are reused; this check does not verify their contents. Gzip extraction checks the stream CRC. Interrupted downloads are discarded and retried from the beginning. Delete damaged packs before retrying.

### Storage and cancellation

`models.installedBytes()` returns the total size in bytes of installed .ttpack files (not partial downloads). `models.deleteLanguage("fa")` removes that language's shared packs for both directions; `models.deleteCore()` removes the shared core. Close all translators before deleting packs. Deletion is synchronized with downloads on the same ModelManager instance; use one manager per directory and coordinate access across instances.

For cancellable downloads, create a token for each request and keep it where the UI can access it:

```java
ModelManager.CancellationToken token = new ModelManager.CancellationToken();
// Worker thread:
models.download("en", "fa", (file, percent) -> { /* update UI via main thread */ }, token);
// From another thread, to cancel: token.cancel();
```

Cancellation throws `InterruptedIOException` on the worker thread and removes the current partial file. Previously completed packs remain installed. Cancellation is cooperative: a blocking network read may wait until its timeout. Catch `IOException` and check `token.isCancelled()` to distinguish cancellation. The token cannot be reused after cancellation. Call download and open on a worker thread; dispatch UI updates to the main thread. The caller must close the translator.

### Translation options (Rust and Java)

Rust already exposes `TranslateOptions` and `Translator::translate_with_options`. The C ABI now also exposes `tinytranslate_translate_options`; the original function remains available. Java exposes the same per-request settings:

```java
TranslationOptions options = new TranslationOptions.Builder()
    .beamSize(2)
    .html(false)
    .lengthPenalty(0.6f)
    .maxTokensPerChunk(0)
    .controls(TranslationOptions.FORMAL | TranslationOptions.SPEAKER_MALE)
    .build();
String result = translator.translate("Hello world", options);
```

Defaults: beam 4 (0 also selects default), plain text, length penalty 0.6, automatic token budget (0), automatic controls (0). Beam 1 is greedy; 2–8 use beam search. A positive token limit caps output per chunk. Length penalty affects beam ranking. HTML mode uses the existing Telegram HTML processing and link placeholder conventions in the C header. Control flags include speaker/addressee gender, formality and plural you; effects depend on the target language and model. `TranslationOptions.variantForLocale("en-GB")` returns the variant bits to OR with other flags, matching Rust `ctrl_mask_for_locale`. Use a locale matching the target language. Unknown locales select the default variant.

Rust example:

```rust
use tinytranslate::TranslateOptions;
let result = translator.translate_with_options("Hello world", TranslateOptions {
    beam: 2,
    ..Default::default()
});
```

The low-level `TinyTranslate` constructor still accepts five explicit paths (core, source, source input, destination, destination output). Beam 1 is greedy, 2 is faster beam search, 4 is the default quality setting (0 selects default). Controls are the bitmask described in include/tinytranslate.h. The wrapper currently supports plain text, not streaming or HTML.

### Build

Install Rust, Android SDK 35, NDK 27.2.12479018, CMake 3.22.1, JDK 17 and Gradle 8.9. The workflow builds Rust static libraries for each ABI before invoking Gradle. See .github/workflows/android-library.yml for the exact commands. Model packs are downloaded separately by ModelManager. Android integration is experimental; device testing is required.

### Sample app

The sample source remains in `android/sample` for reference, but is no longer included in the Gradle build or published in releases. The workflow publishes only the AAR.

### Maven Central smoke test

On the `android-central-smoke-test` branch, the sample builds against the published `io.github.soebb:tinytranslate-android:0.1.0` dependency, not the local bridge. Run the **Maven Central smoke test** workflow manually to build the sample APK. This checks dependency resolution and compilation; on-device translation still requires installing the APK and downloading the model packs.
