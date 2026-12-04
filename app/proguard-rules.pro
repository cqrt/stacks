# Junrar pulls in slf4j and commons logging it never needs on Android.
-dontwarn org.slf4j.**
-dontwarn org.apache.**
-dontwarn javax.annotation.**

# OkHttp on Android uses its own platform checks.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
