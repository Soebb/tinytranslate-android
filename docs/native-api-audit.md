# Native API coverage

Snapshot: bundled Rust source in this repository. Compare again when updating upstream.

| Native C API | Android Java |
|---|---|
| version | TinyTranslate.nativeVersion() |
| core_load / core_load_file | Core(path); file loading only |
| core_free | Core.close() |
| load / load_file | TinyTranslate(Core, paths) or ModelManager.open(core, source, target); file loading only |
| free | TinyTranslate.close() |
| set_threads | TinyTranslate.setThreads(); native clamps to 1–16 |
| set_parallel_for | useNativeParallelFor(threads): optional native synchronous scheduler; no Java callback |
| translate / translate_options | translate(text, options) |
| string_free | Managed by JNI |
| stream_new / next / free | stream(), Stream.next(), Stream.close(); upstream streaming defaults |

## Rust API beyond the C ABI

- src_lang / tgt_lang and translate_ids are exposed as sourceLanguage(), targetLanguage() and translateIds(). with_threads is applied internally; Stream.tokenCount() reports progress.
- Rust byte-buffer loading and low-level model, tokenizer, kernel and parallel runtime APIs are not exposed. The Java wrapper is a high-level Android API, not a binding for every Rust internal.
- Extended stream options and tokenCount are exposed through the Android extension ABI.
- HTML mode uses the native Telegram HTML codec. It is not a general HTML parser or sanitizer. Supported tags, emoji and numeric link placeholders are handled by Rust; host applications must resolve placeholder IDs and validate output before rendering.
- The optional native scheduler implements the C parallel-for callback synchronously. A user-supplied Java callback is not exposed; benchmark the scheduler on device before production use.

## Validation

Build the Android library with the existing Android library workflow. On a device, test shared core with two directions, closing core after opening translators, streaming to completion and early close, thread settings, HTML tags/links/emoji and plain text. Compilation alone does not validate translation quality or memory savings.
