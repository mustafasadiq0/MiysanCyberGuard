package iq.moc.cyberguard.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offline retrieval over the policy document (BM25F over title/keywords/example questions/text,
 * plus concept expansion, fuzzy matching and example-question similarity).
 * It only ever returns passages that exist in the document; it never generates text.
 */
public final class SearchEngine {

    public enum Role { EMPLOYEE, SPECIALIST }

    public static final class Hit {
        public final KnowledgeBase.Unit unit;
        public final double score;
        public final double coverage;      // share of the question's meaning (idf mass) found in this passage, 0..1
        public final List<String> keyLines; // the most relevant lines of the passage, verbatim
        Hit(KnowledgeBase.Unit u, double s, double c, List<String> k) { unit = u; score = s; coverage = c; keyLines = k; }
    }

    public static final class Result {
        public final List<Hit> hits;
        public final boolean confident;
        public final boolean outOfScope;
        Result(List<Hit> h, boolean c, boolean o) { hits = h; confident = c; outOfScope = o; }
    }

    private static final int F_TITLE = 0, F_POL = 1, F_KEYS = 2, F_QS = 3, F_TEXT = 4, NF = 5;
    private static final double[] W = {3.0, 1.2, 2.6, 2.2, 1.0};
    private static final double[] B = {0.5, 0.3, 0.4, 0.5, 0.75};
    private static final double K1 = 1.4;

    private final KnowledgeBase kb;
    private final List<Map<String, Integer>[]> tf = new ArrayList<Map<String, Integer>[]>();
    private final List<int[]> lens = new ArrayList<int[]>();
    private final List<List<Set<String>>> qSets = new ArrayList<List<Set<String>>>();
    private final List<Set<String>> allTerms = new ArrayList<Set<String>>();
    private final double[] avgLen = new double[NF];
    private final Map<String, Integer> df = new HashMap<String, Integer>();
    private final Map<String, Set<String>> vocabGrams = new HashMap<String, Set<String>>();
    private final int N;

    @SuppressWarnings("unchecked")
    public SearchEngine(KnowledgeBase kb) {
        this.kb = kb;
        N = kb.units().size();
        for (KnowledgeBase.Unit u : kb.units()) {
            StringBuilder qs = new StringBuilder();
            List<Set<String>> qsets = new ArrayList<Set<String>>();
            for (String q : u.questions) { qs.append(q).append(' '); qsets.add(new HashSet<String>(ArabicText.stems(q))); }
            String[] fields = {u.title, u.policy, u.keywords, qs.toString(), u.text};
            Map<String, Integer>[] m = new Map[NF];
            int[] l = new int[NF];
            Set<String> all = new HashSet<String>();
            for (int f = 0; f < NF; f++) {
                m[f] = new HashMap<String, Integer>();
                List<String> st = ArabicText.stems(fields[f]);
                l[f] = st.size();
                avgLen[f] += st.size();
                for (String s : st) { Integer c = m[f].get(s); m[f].put(s, c == null ? 1 : c + 1); all.add(s); }
            }
            for (String s : all) { Integer c = df.get(s); df.put(s, c == null ? 1 : c + 1); }
            tf.add(m); lens.add(l); qSets.add(qsets); allTerms.add(all);
        }
        for (int f = 0; f < NF; f++) avgLen[f] = Math.max(1.0, avgLen[f] / Math.max(1, N));
        for (String t : df.keySet()) vocabGrams.put(t, ArabicText.trigrams(t));
    }

    private double idf(String t) {
        Integer d = df.get(t);
        int n = d == null ? 0 : d;
        return Math.log(1.0 + (N - n + 0.5) / (n + 0.5));
    }

    /** Query terms with weights: original stems 1.0, fuzzy matches 0.7, concept expansions 0.55. */
    private Map<String, Double> queryTerms(String question, List<String> originals, Map<String, Map<String, Double>> credits) {
        Map<String, Double> q = new LinkedHashMap<String, Double>();
        for (String s : ArabicText.stems(question)) {
            originals.add(s);
            Map<String, Double> cr = credits.get(s);
            if (cr == null) { cr = new HashMap<String, Double>(); credits.put(s, cr); }
            if (df.containsKey(s)) { put(q, s, 1.0); put(cr, s, 1.0); }
            else {
                // fuzzy: closest vocabulary terms by trigram Jaccard
                Set<String> g = ArabicText.trigrams(s);
                String best = null; double bj = 0;
                for (Map.Entry<String, Set<String>> e : vocabGrams.entrySet()) {
                    double j = jaccard(g, e.getValue());
                    if (j > bj) { bj = j; best = e.getKey(); }
                }
                if (best != null && bj >= 0.5) { put(q, best, 0.7); put(cr, best, 0.6); }
            }
            for (String x : Synonyms.expand(s)) if (df.containsKey(x)) { put(q, x, 0.55); put(cr, x, 0.8); }
        }
        return q;
    }

    private static void put(Map<String, Double> m, String k, double w) {
        Double p = m.get(k);
        if (p == null || p < w) m.put(k, w);
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        int inter = 0;
        for (String x : a) if (b.contains(x)) inter++;
        int uni = a.size() + b.size() - inter;
        return uni == 0 ? 0 : (double) inter / uni;
    }

    public Result search(String rawQuestion, Role role, int maxHits) {
        String question = rawQuestion == null ? "" : rawQuestion;
        if (question.length() > ArabicText.MAX_QUERY_CHARS) question = question.substring(0, ArabicText.MAX_QUERY_CHARS);
        List<String> originals = new ArrayList<String>();
        Map<String, Map<String, Double>> credits = new LinkedHashMap<String, Map<String, Double>>();
        final Map<String, Double> q = queryTerms(question, originals, credits);
        boolean definitional = isDefinitional(question, originals.size());
        if (q.isEmpty()) return new Result(Collections.<Hit>emptyList(), false, !originals.isEmpty());

        double totalMass = 0;
        for (Map.Entry<String, Double> e : q.entrySet()) totalMass += e.getValue() * idf(e.getKey());
        // mass of the user's own words only (expansions are helpers, not requirements)
        // Every word the user typed counts toward coverage, including words absent from the document
        // (they get maximum idf), so off-topic questions score low coverage and are rejected.
        double origMass = 0;
        for (String o : credits.keySet()) origMass += idf(o);

        List<Hit> hits = new ArrayList<Hit>();
        for (int i = 0; i < N; i++) {
            Map<String, Integer>[] m = tf.get(i);
            int[] l = lens.get(i);
            double score = 0, matchedAll = 0;
            for (Map.Entry<String, Double> e : q.entrySet()) {
                String t = e.getKey();
                double tfw = 0;
                for (int f = 0; f < NF; f++) {
                    Integer c = m[f].get(t);
                    if (c == null) continue;
                    tfw += W[f] * c / (1 - B[f] + B[f] * l[f] / avgLen[f]);
                }
                if (tfw == 0) continue;
                double id = idf(t);
                score += e.getValue() * id * (tfw * (K1 + 1)) / (tfw + K1);
                matchedAll += e.getValue() * id;
            }
            if (score <= 0) continue;
            // similarity to example questions (idf-weighted coverage of the query)
            double bestQ = 0;
            for (Set<String> qs : qSets.get(i)) {
                double hit = 0;
                for (Map.Entry<String, Double> e : q.entrySet()) if (qs.contains(e.getKey())) hit += e.getValue() * idf(e.getKey());
                if (hit > bestQ) bestQ = hit;
            }
            score += 6.0 * (bestQ / totalMass);
            double matchedOrig = 0;
            Set<String> present = allTerms.get(i);
            for (Map.Entry<String, Map<String, Double>> o : credits.entrySet()) {
                double c = 0;
                for (Map.Entry<String, Double> t : o.getValue().entrySet()) if (present.contains(t.getKey()) && t.getValue() > c) c = t.getValue();
                matchedOrig += c * idf(o.getKey());
            }
            double coverage = origMass > 0 ? Math.min(1.0, matchedOrig / origMass) : matchedAll / totalMass;
            score *= 0.55 + 0.45 * coverage;
            KnowledgeBase.Unit u = kb.units().get(i);
            boolean general = "all".equals(u.audience);
            if (definitional && u.id.startsWith("def-")) score *= 1.35;
            if (role == Role.EMPLOYEE && general) score *= 1.12;
            if (role == Role.SPECIALIST && !general) score *= 1.12;
            hits.add(new Hit(u, score, coverage, null));
        }
        Collections.sort(hits, new Comparator<Hit>() {
            public int compare(Hit a, Hit b) { return Double.compare(b.score, a.score); }
        });
        List<Hit> top = new ArrayList<Hit>();
        for (int i = 0; i < hits.size() && top.size() < maxHits; i++) {
            Hit h = hits.get(i);
            if (i > 0 && h.score < 0.45 * hits.get(0).score) break;
            top.add(new Hit(h.unit, h.score, h.coverage, keyLines(h.unit, q)));
        }
        boolean confident = !top.isEmpty() && top.get(0).coverage >= 0.5 && top.get(0).score >= 7.0;
        boolean outOfScope = top.isEmpty() || (top.get(0).coverage < 0.34 || top.get(0).score < 4.0);
        return new Result(top, confident, outOfScope);
    }

    /** "What is X" style questions prefer the glossary (chapter 1). */
    private static boolean isDefinitional(String question, int contentTerms) {
        List<String> w = ArabicText.words(question);
        for (String x : w) if (x.equals("معنى") || x.equals("تعريف") || x.equals("يعني") || x.equals("المقصود") || x.equals("عرف") || x.equals("مفهوم")) return true;
        if (contentTerms <= 2 && w.size() >= 2) {
            String a = w.get(0), b = w.get(1);
            if ((a.equals("ما") || a.equals("شنو") || a.equals("شو")) && (b.equals("هو") || b.equals("هي") || b.equals("هيه") || b.equals("هوه"))) return true;
            if (a.equals("شنو") || a.equals("شنهو") || a.equals("شنهي")) return contentTerms <= 2;
        }
        return false;
    }

    /** Picks the most relevant lines of a passage (verbatim), in document order. */
    private List<String> keyLines(KnowledgeBase.Unit u, Map<String, Double> q) {
        String[] lines = u.text.split("\n");
        final double[] sc = new double[lines.length];
        String[] ctx = new String[lines.length];
        String header = null;
        for (int i = 0; i < lines.length; i++) {
            ctx[i] = header;
            if (isHeader(lines[i])) { header = lines[i].trim(); header = header.substring(0, header.length() - 1); continue; }
            Set<String> st = new HashSet<String>(ArabicText.stems(lines[i]));
            for (Map.Entry<String, Double> e : q.entrySet()) if (st.contains(e.getKey())) sc[i] += e.getValue() * idf(e.getKey());
        }
        List<Integer> idx = new ArrayList<Integer>();
        for (int i = 0; i < lines.length; i++) idx.add(i);
        Collections.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Double.compare(sc[b], sc[a]); }
        });
        List<Integer> pick = new ArrayList<Integer>();
        double best = sc[idx.get(0)];
        for (int i : idx) {
            if (pick.size() >= 3) break;
            if (sc[i] <= 0 || sc[i] < 0.5 * best) break;
            pick.add(i);
        }
        if (pick.isEmpty()) pick.add(0);
        Collections.sort(pick);
        List<String> out = new ArrayList<String>();
        // keep the sub-heading a line belongs to (e.g. "الممارسات الممنوعة") so an item is never shown out of context
        for (int i : pick) out.add(ctx[i] == null || isHeader(lines[i]) ? lines[i] : ctx[i] + CONTEXT_SEP + lines[i]);
        return out;
    }

    /** Separates a line's sub-heading from the line itself in Hit.keyLines. */
    public static final String CONTEXT_SEP = "\u0001";

    private static boolean isHeader(String line) {
        String t = line.trim();
        return t.endsWith(":") && t.length() <= 90;
    }
}
