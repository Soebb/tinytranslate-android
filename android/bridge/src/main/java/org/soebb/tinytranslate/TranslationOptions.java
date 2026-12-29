package org.soebb.tinytranslate;

/** Immutable per-request options matching Rust TranslateOptions. */
public final class TranslationOptions {
    public static final int SPEAKER_FEMALE = 1 << 0, INFORMAL = 1 << 1,
        FORMAL = 1 << 2, PLURAL_YOU = 1 << 3, ADDRESSEE_FEMALE = 1 << 4,
        SPEAKER_MALE = 1 << 5, ADDRESSEE_MALE = 1 << 6;
    public static int variant(int id) { return (id & 7) << 7; }
    /** Regional/script variant bits, matching Rust ctrl_mask_for_locale. */
    public static int variantForLocale(String locale) {
        if(locale==null) return 0;
        switch(locale.trim().toLowerCase(java.util.Locale.ROOT).replace('_','-')) {
            case "uz-cyrl": case "en-gb": case "zh-hant": case "zh-hant-tw": case "zh-tw":
            case "es-es": case "ar-eg": case "de-at": case "fr-ca": case "pt-pt": case "sr-latn":
                return variant(1);
            case "en-au": case "zh-hant-hk": case "zh-hk": case "es-ar": case "ar-lev":
            case "ar-lb": case "ar-sy": case "ar-jo": case "ar-ps": case "de-ch":
                return variant(2);
            case "en-ca": case "ar-glf": case "ar-ae": case "ar-sa": case "ar-kw":
            case "ar-qa": case "ar-bh": case "ar-om": return variant(3);
            default: return 0;
        }
    }
    public static final TranslationOptions DEFAULT = new Builder().build();
    public final int beam, controls, maxTokensPerChunk;
    public final float lengthPenalty;
    public final boolean html;
    private TranslationOptions(Builder b) {
        beam=b.beam; controls=b.controls; maxTokensPerChunk=b.maxTokens;
        lengthPenalty=b.penalty; html=b.html;
    }
    public static final class Builder {
        private int beam=4, controls=0, maxTokens=0;
        private float penalty=0.6f;
        private boolean html=false;
        public Builder beamSize(int value) {
            if(value<0 || value>8) throw new IllegalArgumentException("beam must be 0..8");
            beam=value==0?4:value; return this;
        }
        public Builder controls(int value) {
            if(value<0 || value>1023) throw new IllegalArgumentException("controls must be 10 bits");
            controls=value; return this;
        }
        public Builder html(boolean value) { html=value; return this; }
        public Builder lengthPenalty(float value) {
            if(Float.isNaN(value) || Float.isInfinite(value) || value<0) throw new IllegalArgumentException("invalid length penalty");
            penalty=value; return this;
        }
        public Builder maxTokensPerChunk(int value) {
            if(value<0) throw new IllegalArgumentException("negative token limit");
            maxTokens=value; return this;
        }
        public TranslationOptions build() { return new TranslationOptions(this); }
    }
}
