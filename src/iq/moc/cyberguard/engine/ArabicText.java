package iq.moc.cyberguard.engine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Arabic normalization, tokenization and light stemming. Pure Java, no dependencies. */
public final class ArabicText {
    private ArabicText() {}

    /** Hard cap on query length (OWASP M4: bound all input). */
    public static final int MAX_QUERY_CHARS = 300;

    private static final Set<String> STOP = new HashSet<String>();
    static {
        String[] s = {
            // MSA function words
            "من","في","على","الى","الي","عن","مع","او","ام","ثم","ان","انه","انها","كان","كانت","يكون","تكون","هو","هي","هم","هذا","هذه","ذلك","تلك","هذي","التي","الذي","الذين","اللي","الي",
            "ما","ماذا","لماذا","كيف","متى","اين","هل","كم","اي","ايه","اذا","لو","قد","لا","لم","لن","ليس","غير","بين","عند","حتى","كل","بعض","ايضا","فقط","او","و","ف","ب","ل","ك",
            "عليه","عليها","لها","له","لهم","به","بها","فيه","فيها","منه","منها","عنه","عنها","لدى","لدي","انا","انت","نحن","احنا","اني","هاي","هذول",
            // Iraqi / colloquial question and filler words
            "شنو","شو","شلون","ليش","منو","وين","شكد","اشكد","شسوي","شنسوي","اسوي","نسوي","يسوي","اريد","اريد","ابي","ممكن","اكو","ماكو","هسه","هسة","زين","يعني","لازم","مال","مالت","مالتي","مالي","بالشغل","بالدائرة","بالدايره","بالشركة","بالشركه",
            "اكدر","اقدر","نكدر","نقدر","يكدر","يقدر","تكدر","تقدر","مسموح","مسموحه","يجوز","يمكن","يمكنني","استطيع","هلا","عزيزي","رجاء","رجاءا","لطفا","سؤال","عندي","اعرف","معرفه","اخبرني","قل","قلي","گول","كول",
            "الشركه","الشركة","المؤسسه","المؤسسة","الدائره","الدائرة","الوثيقه","الوثيقة","السياسه","السياسة","الموظف","الموظفين","العاملين","داخل"
        };
        for (String w : s) STOP.add(w);
    }

    /** Normalize Arabic text: strip diacritics/tatweel, unify letter variants, map digits, lowercase Latin. */
    public static String normalize(String in) {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            if (c >= 'ً' && c <= 'ٟ') continue;           // harakat
            if (c == 'ٰ' || c == 'ـ') continue;           // superscript alef, tatweel
            switch (c) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': c = 'ا'; break; // alef forms
                case 'ى': c = 'ي'; break;                 // alef maqsura -> ya
                case 'ة': c = 'ه'; break;                 // ta marbuta -> ha
                case 'ؤ': c = 'و'; break;                 // waw hamza
                case 'ئ': c = 'ي'; break;                 // ya hamza
                case 'گ': c = 'ك'; break;                 // gaf (Iraqi) -> kaf
                case 'ڤ': c = 'ف'; break;                 // veh -> fa
                case 'چ': c = 'ج'; break;                 // tcheh -> jeem
                case 'ی': c = 'ي'; break;                 // farsi ya
                case 'ک': c = 'ك'; break;                 // keheh
                default: break;
            }
            if (c >= '٠' && c <= '٩') c = (char) ('0' + (c - '٠'));
            if (c >= '۰' && c <= '۹') c = (char) ('0' + (c - '۰'));
            if (c == 'ء') continue;                            // bare hamza
            if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
            else sb.append(' ');
        }
        return sb.toString();
    }

    private static final String[] PREFIXES = {"وبال","وال","بال","كال","فال","لل","ال","وب","ول","فب","و","ب","ل","ف","ك"};
    private static final String[] SUFFIXES = {"اتها","اتهم","ياتها","يات","ات","ون","ين","ان","تين","ها","هم","هن","كم","نا","ته","يه","ه","ي","ت"};

    private static boolean isArabic(String w) {
        for (int i = 0; i < w.length(); i++) { char c = w.charAt(i); if (c >= '؀' && c <= 'ۿ') return true; }
        return false;
    }

    /** Light stemmer: strips one prefix and one suffix while keeping at least 3 letters. */
    public static String stem(String w) {
        if (!isArabic(w)) return w;
        String s = w;
        for (String p : PREFIXES) {
            if (s.startsWith(p) && s.length() - p.length() >= 3) { s = s.substring(p.length()); break; }
        }
        for (String x : SUFFIXES) {
            if (s.endsWith(x) && s.length() - x.length() >= 3) { s = s.substring(0, s.length() - x.length()); break; }
        }
        return s;
    }

    public static boolean isStop(String normalizedToken) { return STOP.contains(normalizedToken); }

    /** Tokens of normalized text (no stemming). */
    public static List<String> words(String text) {
        List<String> out = new ArrayList<String>();
        String n = normalize(text);
        int i = 0, len = n.length();
        while (i < len) {
            while (i < len && n.charAt(i) == ' ') i++;
            int j = i;
            while (j < len && n.charAt(j) != ' ') j++;
            if (j > i) out.add(n.substring(i, j));
            i = j;
        }
        return out;
    }

    /** Content stems: normalized, stop words removed, stemmed, length >= 2. */
    public static List<String> stems(String text) {
        List<String> out = new ArrayList<String>();
        for (String w : words(text)) {
            if (STOP.contains(w)) continue;
            String s = stem(w);
            if (s.length() < 2 || STOP.contains(s)) continue;
            out.add(s);
        }
        return out;
    }

    /** Character trigrams of a word (for fuzzy matching of misspellings/dialect forms). */
    public static Set<String> trigrams(String w) {
        Set<String> g = new HashSet<String>();
        String p = "#" + w + "#";
        for (int i = 0; i + 3 <= p.length(); i++) g.add(p.substring(i, i + 3));
        return g;
    }
}
