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

`ModelManager.supportedLanguages()` returns supported tags and aliases from the model catalog. Tags are case-insensitive. Only the core and the packs needed for the requested direction are downloaded. The default directory is the app's private `files/tinytranslate/models`; use `new ModelManager(File)` for a custom directory. Existing nonempty files are reused; this check does not verify their contents. Gzip extraction checks the stream CRC. Interrupted downloads are discarded and retried from the beginning. Delete damaged packs before retrying. Call download and open on a worker thread; dispatch UI updates to the main thread. The caller must close the translator.

The low-level `TinyTranslate` constructor still accepts five explicit paths (core, source, source input, destination, destination output). Beam 1 is greedy, 2 is faster beam search, 4 is the default quality setting (0 selects default). Controls are the bitmask described in include/tinytranslate.h. The wrapper currently supports plain text, not streaming or HTML.

### Build

Install Rust, Android SDK 35, NDK 27.2.12479018, CMake 3.22.1, JDK 17 and Gradle 8.9. The workflow builds Rust static libraries for each ABI before invoking Gradle. See .github/workflows/android-library.yml for the exact commands. Model packs are downloaded separately by ModelManager. Android integration is experimental; device testing is required.

### Sample app

The sample source remains in `android/sample` for reference, but is no longer included in the Gradle build or published in releases. The workflow publishes only the AAR.
