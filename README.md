# TesterSDK (Android)

مكتبة Android لربط المختبِرين ورصد جلساتهم وإرسالها موقّعة إلى منصة الاختبار.

## بناء الـ AAR

```bash
# من جذر مشروع الـ SDK
./gradlew :testersdk:assembleRelease
```

الناتج:
```
testersdk/build/outputs/aar/testersdk-release.aar
```

> ملاحظة: يتطلّب البناء Android SDK مثبّتاً (متغيّر ANDROID_HOME أو ملف local.properties).
> إن لم يوجد wrapper، شغّل `gradle wrapper` مرة واحدة أو افتح المشروع في Android Studio.

## طرق التوزيع

### 1) ملف AAR مباشر (الأبسط)
سلّم `testersdk-release.aar` للمطوّر، يضعه في `app/libs/` ويضيف:
```kotlin
dependencies {
    implementation(files("libs/testersdk-release.aar"))
    // اعتماديات الـ SDK لا تُحزَم داخل AAR — يضيفها المضيف:
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.lifecycle:lifecycle-process:2.7.0")
    implementation("com.android.installreferrer:installreferrer:2.2")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}
```

### 2) Maven محلي (لاختبار النشر)
```bash
./gradlew :testersdk:publishReleasePublicationToLocalRepoRepository
```
ثم يشير المطوّر إلى `build/local-maven` كمستودع، ويستورد:
```kotlin
implementation("com.testerplatform:testersdk:1.0.0")
```

### 3) JitPack (توزيع عام بلا خادم)
ادفع المشروع إلى GitHub وأنشئ tag، ثم يستورده أي مطوّر:
```kotlin
// settings.gradle.kts (المضيف)
maven { url = uri("https://jitpack.io") }

// app/build.gradle.kts (المضيف)
// مشروع متعدّد الوحدات → نقطة بين المستخدم والمستودع، واسم الوحدة كـ artifact:
implementation("com.github.<user>.<repo>:testersdk:1.0.0")
```
هذه الطريقة تبني الـ AAR على خوادم JitPack تلقائياً، فلا تحتاج توليده يدوياً.

## التهيئة في تطبيق المضيف

```kotlin
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        TesterSDK.init(
            context = this,
            appKey = "pk_live_...",
            endpoint = "https://api.yourplatform.com"
        )
    }
}
```

عند توفّر اعتماديات الـ SDK في المضيف (الطريقة 2 و3 تحلّها تلقائياً)، يكفي `init` بسطر واحد.
