-keep public class iq.moc.cyberguard.MainActivity { public protected *; }
-dontwarn **
-optimizationpasses 3
-allowaccessmodification
-repackageclasses 'x'
-renamesourcefileattribute ''
-keepattributes !SourceFile,!LineNumberTable
# strip any logging calls should they be added later (OWASP M9)
-assumenosideeffects class android.util.Log { *; }
-dontnote **
