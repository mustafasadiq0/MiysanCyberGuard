package iq.moc.cyberguard;

/** Curated example questions shown as tappable chips. Each one is verified against the engine at build time. */
final class Examples {
    private Examples() {}

    static final String[] EMPLOYEE = {
        "هل يجوز استخدام الفلاشة على حاسوب العمل؟",
        "ما شروط كلمة المرور القوية؟",
        "وصلتني رسالة بريد مشبوهة، ماذا أفعل؟",
        "هل يجوز استخدام Gmail للمراسلات الرسمية؟",
        "ظهر تحذير فيروس على جهازي، ماذا أفعل؟",
        "هل يجوز ربط هاتفي الشخصي بشبكة الشركة؟",
        "ما هي سياسة المكتب النظيف؟",
        "كيف أتعامل مع الزوار؟",
        "هل يجوز استخدام VPN في العمل؟",
        "ما عقوبة مخالفة سياسات أمن المعلومات؟",
        "ماذا يحدث لحسابي عند انتهاء خدمتي؟",
        "هل يجوز العمل خارج أوقات الدوام؟",
        "هل يجوز إعطاء كلمة المرور لزميلي؟",
        "أين أحفظ ملفات العمل؟",
    };

    static final String[] SPECIALIST = {
        "ما أولويات الاستجابة للحوادث الأمنية؟",
        "ما متطلبات أمن الخوادم؟",
        "ما المطلوب في إدارة مفاتيح التشفير؟",
        "ما واجبات مدير النظام في أمن الشبكات؟",
        "ما شروط التعاقد مع مزود خارجي؟",
        "ما صلاحيات فريق التدقيق؟",
        "كيف أتلف وثيقة سرية للغاية؟",
        "هل يجوز استخدام البيانات الحقيقية في اختبار الأنظمة؟",
        "ما شروط العمل عن بعد والاتصال بشبكة الشركة؟",
        "ما مستويات تصنيف المعلومات؟",
        "كيف أطلب مشاركة بيانات من جهة حكومية أخرى؟",
        "ما واجبات مدير أمن المعلومات؟",
        "ما محتوى تقرير التدقيق؟",
        "ما واجبات مدير النظام في النسخ الاحتياطي؟",
    };

    /** Expected passage for each example (same order), used by the build-time test. */
    static final String[] EMPLOYEE_EXPECT = {
        "p11-pc-users", "p20-password-rules", "p23-email-users", "p2-email", "p18-malware-users", "p12-mobile|p11-pc-users",
        "p13-clean-desk", "p10-visitors|p4-hr", "p2-internet-no", "roles-org-discipline", "p5-hiring-exit", "p10-afterhours",
        "p2-accounts|p20-password-rules", "p15-backup-users|p11-pc-users|p16-network-ism-users",
    };
    static final String[] SPECIALIST_EXPECT = {
        "p25-incident-plan", "p22-servers", "p24-crypto", "p16-network-admin", "p14-outsourcing|p14-org", "p6-powers",
        "p8-table-ts", "p27-sdlc", "p19-remote", "p8-levels", "p1-mechanism", "roles-ism", "p6-team-reports", "p15-backup",
    };
}
