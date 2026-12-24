# KORU — Android

**Slogan:** Bir adım önceden koru.

KORU; para, hak ve zaman kayıplarını erkenden fark etmeye yardımcı olmayı hedefleyen bir koruma uygulamasıdır.

## Android teknoloji temeli
- Kotlin
- Jetpack Compose + Material 3
- MVVM mimarisine uygun modüler başlangıç
- Minimum Android: API 24
- Compile / Target SDK: 35
- Java 17

## Şu anki durum
Bu depo ilk Android arayüz iskeletini içerir. Ana sayfa ve dört sekmeli gezinme hazırlanmıştır. Belgeler, Koruma ve Profil sayfaları şimdilik yer tutucudur.

Henüz gerçek belge yükleme, OCR, şifreleme, hesap sistemi, bildirim, ödeme takibi, ülkeye göre hukuk kontrolü veya risk tespiti yoktur. Bu nedenle uygulama henüz gerçek koruma hizmeti sunmaz ve üretim kullanımı için hazır değildir.

## İlk geliştirme sırası
1. Proje yapısını ve tema sistemini sağlamlaştırma
2. Yerel veri katmanı (Room) ve kullanıcı tercihleri
3. Belge kaydı ve güvenli dosya saklama
4. Fiş/fatura tarama ve OCR
5. Garanti ve iade son tarihi takibi
6. Abonelik ve yinelenen ödeme takibi
7. Türkiye için kaynak gösteren hak rehberi
8. Bildirimler ve güvenlik kontrolleri

## Build
Android Studio ile projeyi açıp Gradle senkronizasyonu yapın ve app yapılandırmasını çalıştırın. Bu başlangıç deposuna henüz Gradle Wrapper eklenmemiştir; yerel Gradle/Android Studio kurulumu gerekir.
