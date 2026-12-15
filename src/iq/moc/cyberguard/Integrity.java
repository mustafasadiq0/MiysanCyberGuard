package iq.moc.cyberguard;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

import iq.moc.cyberguard.engine.KnowledgeBase;

/**
 * Runtime self-checks (OWASP Mobile M7 / M8):
 * - the APK must be signed with the official release certificate (blocks repackaged copies that
 *   could carry altered "policies"),
 * - the app must not be debuggable,
 * - the bundled knowledge base must match its build-time SHA-256 (checked in KnowledgeBase.load).
 */
final class Integrity {
    private Integrity() {}

    /** SHA-256 of the DER-encoded release signing certificate. Set by the build script. */
    static final String EXPECTED_CERT_SHA256 = "@@CERT_SHA256@@";

    static final class Report {
        final boolean signatureOk, notDebuggable;
        Report(boolean s, boolean d) { signatureOk = s; notDebuggable = d; }
        boolean ok() { return signatureOk && notDebuggable; }
    }

    @SuppressWarnings("deprecation")
    static Report check(Context ctx) {
        boolean sigOk = false;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), PackageManager.GET_SIGNATURES);
            Signature[] sigs = pi.signatures;
            if (sigs != null && sigs.length == 1) {
                sigOk = EXPECTED_CERT_SHA256.equals(KnowledgeBase.sha256(sigs[0].toByteArray()));
            }
        } catch (Exception e) {
            sigOk = false;
        }
        boolean debuggable = (ctx.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return new Report(sigOk, !debuggable);
    }
}
