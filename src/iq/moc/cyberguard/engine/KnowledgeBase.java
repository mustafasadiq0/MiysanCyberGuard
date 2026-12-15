package iq.moc.cyberguard.engine;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only knowledge base built from the policy document. Integrity is verified with SHA-256 before use. */
public final class KnowledgeBase {

    /** SHA-256 of assets/kb.dat, fixed at build time (OWASP M7/M10: detect tampering of bundled content). */
    public static final String EXPECTED_SHA256 = "@@KB_SHA256@@";

    public static final class Unit {
        public final String id, chapter, policy, title, page, audience, keywords, text;
        public final List<String> questions;
        Unit(String[] f) {
            id = f[0]; chapter = f[1]; policy = f[2]; title = f[3]; page = f[4]; audience = f[5]; keywords = f[6];
            List<String> q = new ArrayList<String>();
            if (f[7].length() > 0) for (String s : f[7].split("\u001d")) q.add(s);
            questions = Collections.unmodifiableList(q);
            text = f[8];
        }
    }

    private final List<Unit> units;

    private KnowledgeBase(List<Unit> u) { units = Collections.unmodifiableList(u); }

    public List<Unit> units() { return units; }

    public Unit byId(String id) {
        for (Unit u : units) if (u.id.equals(id)) return u;
        return null;
    }

    public static KnowledgeBase load(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 8 * 1024 * 1024) throw new IOException("knowledge base too large");
            bos.write(buf, 0, n);
        }
        byte[] data = bos.toByteArray();
        if (!EXPECTED_SHA256.startsWith("@@") && !EXPECTED_SHA256.equals(sha256(data)))
            throw new SecurityException("knowledge base integrity check failed");
        String s = new String(data, "UTF-8");
        List<Unit> list = new ArrayList<Unit>();
        for (String rec : s.split("\u001e")) {
            String[] f = rec.split("\u001f", -1);
            if (f.length != 9) throw new IOException("bad record");
            list.add(new Unit(f));
        }
        return new KnowledgeBase(list);
    }

    public static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
