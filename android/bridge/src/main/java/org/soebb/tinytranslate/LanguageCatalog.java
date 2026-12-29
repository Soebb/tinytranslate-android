package org.soebb.tinytranslate;

import java.util.*;

final class LanguageCatalog {
    private static final Map<String,String> LANGUAGES = new LinkedHashMap<>();
    static {
        add(new String[]{"en","en-us","en-gb","en-au","en-ca"}, "en");
        add(new String[]{"ru","ru-ru"}, "ru");
        add(new String[]{"zh","zh-hans","zh-cn","zh-sg","zh-hant","zh-tw","zh-hant-tw","zh-hant-hk","zh-hk"}, "zh");
        add(new String[]{"uk","uk-ua"}, "uk");
        add(new String[]{"uz","uz-latn","uz-uz","uz-cyrl"}, "uz");
        add(new String[]{"es","es-es","es-419","es-mx","es-ar","es-us"}, "es");
        add(new String[]{"ar","ar-sa","ar-eg","ar-ae","ar-msa","ar-lev","ar-glf","ar-lb","ar-sy","ar-jo","ar-ps","ar-kw","ar-qa","ar-bh","ar-om"}, "ar");
        add(new String[]{"fa","fa-ir"}, "fa");
        add(new String[]{"tr","tr-tr"}, "tr");
        add(new String[]{"de","de-de","de-at","de-ch"}, "de");
        add(new String[]{"fr","fr-fr","fr-ca","fr-be","fr-ch"}, "fr");
        add(new String[]{"vi","vi-vn"}, "vi");
        add(new String[]{"id","id-id","in"}, "id");
        add(new String[]{"ko","ko-kr"}, "ko");
        add(new String[]{"pt","pt-br","pt-pt"}, "pt");
        add(new String[]{"it","it-it","it-ch"}, "it");
        add(new String[]{"pl","pl-pl"}, "pl");
        add(new String[]{"he","he-il","iw"}, "he");
        add(new String[]{"ja","ja-jp"}, "ja");
        add(new String[]{"sr","sr-cyrl","sr-latn","sr-rs"}, "sr");
        add(new String[]{"my","my-mm"}, "my");
        add(new String[]{"ro","ro-ro","ro-md"}, "ro");
        add(new String[]{"nl","nl-nl","nl-be"}, "nl");
        add(new String[]{"cs","cs-cz"}, "cs");
        add(new String[]{"th","th-th"}, "th");
        add(new String[]{"el","el-gr"}, "el");
        add(new String[]{"sk","sk-sk"}, "sk");
        add(new String[]{"bg","bg-bg"}, "bg");
        add(new String[]{"be","be-by"}, "be");
        add(new String[]{"hu","hu-hu"}, "hu");
        add(new String[]{"bn","bn-bd","bn-in"}, "bn");
        add(new String[]{"km","km-kh"}, "km");
        add(new String[]{"ms","ms-my","ms-sg"}, "ms");
        add(new String[]{"hi","hi-in"}, "hi");
        add(new String[]{"kk","kk-kz"}, "kk");
        add(new String[]{"hr","hr-hr"}, "hr");
        add(new String[]{"az","az-latn","az-az"}, "az");
        add(new String[]{"tg","tg-tj"}, "tg");
        add(new String[]{"am","am-et"}, "am");
        add(new String[]{"no","nb","nb-no","nn","nn-no"}, "no");
        add(new String[]{"sv","sv-se"}, "sv");
        add(new String[]{"fi","fi-fi"}, "fi");
        add(new String[]{"da","da-dk"}, "da");
        add(new String[]{"ky","ky-kg"}, "ky");
        add(new String[]{"hy","hy-am"}, "hy");
        add(new String[]{"ca","ca-es"}, "ca");
        add(new String[]{"bs","bs-ba"}, "bs");
        add(new String[]{"lt","lt-lt"}, "lt");
        add(new String[]{"ur","ur-pk","ur-in"}, "ur");
        add(new String[]{"mt","mt-mt"}, "mt");
        add(new String[]{"ka","ka-ge"}, "ka");
        add(new String[]{"sl","sl-si"}, "sl");
        add(new String[]{"mn","mn-mn"}, "mn");
        add(new String[]{"lv","lv-lv"}, "lv");
        add(new String[]{"mk","mk-mk"}, "mk");
        add(new String[]{"af","af-za"}, "af");
        add(new String[]{"et","et-ee"}, "et");
        add(new String[]{"sq","sq-al"}, "sq");
        add(new String[]{"ku","ku-tr","kmr"}, "ku");
        add(new String[]{"mr","mr-in"}, "mr");
        add(new String[]{"ta","ta-in","ta-lk","ta-sg"}, "ta");
        add(new String[]{"te","te-in"}, "te");
        add(new String[]{"ml","ml-in"}, "ml");
        add(new String[]{"si","si-lk"}, "si");
        add(new String[]{"tk","tk-tm"}, "tk");
        add(new String[]{"kn","kn-in"}, "kn");
        add(new String[]{"pa","pa-in","pa-guru"}, "pa");
        add(new String[]{"gu","gu-in"}, "gu");
        add(new String[]{"or","or-in","ory"}, "or");
        add(new String[]{"as","as-in"}, "as");
        add(new String[]{"lo","lo-la"}, "lo");
        add(new String[]{"is","is-is"}, "is");
        add(new String[]{"tt","tt-ru"}, "tt");
        add(new String[]{"ba","ba-ru"}, "ba");
        add(new String[]{"yue","yue-hant","zh-hk","zh-mo"}, "yue");
        add(new String[]{"tl","tl-ph","fil","fil-ph"}, "tl");
        add(new String[]{"gl","gl-es"}, "gl");
        add(new String[]{"so","so-so"}, "so");
        add(new String[]{"cy","cy-gb"}, "cy");
        add(new String[]{"jv","jv-id"}, "jv");
        add(new String[]{"ps","ps-af"}, "ps");
        add(new String[]{"ne","ne-np"}, "ne");
    }
    private static void add(String[] aliases, String base) {
        for (String alias : aliases) LANGUAGES.put(alias, base);
    }
    static String resolve(String code) {
        if (code == null) throw new IllegalArgumentException("Language is null");
        String base = LANGUAGES.get(code.toLowerCase(Locale.ROOT));
        if (base == null) throw new IllegalArgumentException("Unsupported language: " + code);
        return base;
    }
    static Set<String> codes() { return Collections.unmodifiableSet(LANGUAGES.keySet()); }
    private LanguageCatalog() {}
}
