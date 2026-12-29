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
- **Stable HTML tags support**: model supports natively `<b>`,`<i>`,`<u>`,`<s>`,`<spoiler>`,`<blockquote>`,`<a>`,`<code>`,`<pre>`, `<emoji>`, each as one token. With `is_html=1`, the host app marks a standalone link as `<a href="123" />` or a translatable label as `<a href="123">text</a>`. TinyTranslate restores the tags with their original IDs. The app resolves each ID to its destination. Each chunk supports 16 standalone links and 16 labeled links. Bare URLs, mentions, hashtags, email addresses and commands are ordinary text.
- **Gender of speaker and listener**: model supports passing gender of first and second person pronouns (`I` and `you`)

### License

tinytranslate, including the model files in `models/`, is licensed under the [GNU General Public License v3.0 or later](LICENSE), with an [additional permission for app stores](LICENSE-EXCEPTION.md). If you distribute the app with this library or models, either for non-commercial or commercial use, please contribute to open source and release source code of your app.

### Attribution

Models and datasets used throughout training:

- [Tencent Hy-MT3](https://huggingface.co/tencent/Hy-MT3-30B-A3B-FP8), [Qwen3.8](https://huggingface.co/Qwen/Qwen3.8-27B-FP8)
- [FineWeb](https://huggingface.co/datasets/HuggingFaceFW/fineweb), [FineWeb2](https://huggingface.co/datasets/HuggingFaceFW/fineweb-2), [HPLT](https://huggingface.co/datasets/HPLT/HPLT2.0_cleaned), [Wikipedia](https://huggingface.co/datasets/wikimedia/wikipedia)
- [Aya](https://huggingface.co/datasets/CohereForAI/aya_dataset), [OpenAssistant](https://huggingface.co/datasets/OpenAssistant/oasst2)
