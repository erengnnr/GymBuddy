# GymBuddy

GymBuddy, antrenman programı hazırlamak ve antrenman geçmişini takip etmek için geliştirdiğim bir Android uygulaması. Tarayıcıda çalışan bir Web PWA sürümü de var.

## Web sürümü

- [GymBuddy’yi tarayıcıda aç](https://gymbuddy-83bed.web.app/)
- [Web PWA kaynak kodu]({{WEB_REPO_URL}})

## Özellikler

- Kas gruplarına göre egzersizleri keşfetme
- Hazır programlara göz atma, kendi programını oluşturma ve bağlantıyla paylaşma
- Antrenman sırasında set, tekrar ve ağırlıkları kaydetme
- Antrenman geçmişini takvimden görüntüleme ve vücut ölçümlerini takip etme
- Kalori ve vücut yağ oranı hesaplayıcıları ile tarif rehberi

## Teknolojiler

| Bileşen | Teknoloji |
| --- | --- |
| Android | Kotlin, XML ve View Binding |
| Yerel veri | Room |
| Hesap ve paylaşım | Firebase Authentication ve Cloud Firestore |
| Derleme | Gradle Kotlin DSL ve Gradle Wrapper |

## Android projesini çalıştırma

1. Repoyu klonla ve proje kökünü Android Studio’da aç. Android SDK Platform 36’yı kur ve Gradle için JDK 17 kullan.
2. Kendi Firebase projene `com.example.gymbuddy` paket adıyla bir Android uygulaması ekle. İndirdiğin `google-services.json` dosyasını `app/google-services.json` yoluna koy.
3. Hesap özelliklerini denemek için Firebase Authentication’da **Email/Password** sağlayıcısını etkinleştir. Google ile giriş için **Google** sağlayıcısını ve kullandığın imzanın SHA-1 parmak izini ekle. Firebase yapılandırmasını yeniden indir.
4. Firestore kullanan özellikleri denemek için veritabanını oluştur ve uygulamanın ihtiyaçlarına uygun erişim kurallarını kendi Firebase projen için yapılandır.
5. **Run** ile uygulamayı emülatörde veya Android cihazda aç. Windows’ta terminalden debug APK oluşturmak için aşağıdaki komutu kullan.

```powershell
.\gradlew.bat assembleDebug
```

Minimum Android sürümü **Android 8.0 (API 26)**.
