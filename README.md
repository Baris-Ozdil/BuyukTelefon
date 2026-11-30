# Büyük Telefon

Yaşlılar için sade bir **gelen arama ekranı** (Android). Telefon çalınca arayanın adı ve rehber fotoğrafı büyük gösterilir; aramayı açmak veya reddetmek için kaydırma yerine **tek dokunuşluk iki büyük buton** vardır.

| Gelen arama | Görüşmede |
|---|---|
| Fotoğraf, büyük isim, solda yeşil **AÇ**, sağda kırmızı **REDDET** | Tek büyük kırmızı **KAPAT** |

## Özellikler
- Arayanın adı ve fotoğrafı rehberden; rehberde yoksa numara ve varsayılan kişi ikonu
- Tek dokunuşla aç / reddet / kapat
- Kilit ekranında ve ekran kapalıyken de açılır
- **Görüşme sürerken ikinci arama:** sarı bir uyarı kiminle konuşulduğunu gösterir. **AÇ** mevcut görüşmeyi kapatıp yeni aramayı açar (karışıklık olmasın diye beklemeye alma yok), **REDDET** mevcut görüşmeyi sürdürür
- Bir görüşme beklemeye düşerse büyük **DEVAM** / **KAPAT** butonları

## Nasıl çalışır
Uygulama Android'in **varsayılan telefon uygulaması** olur (`RoleManager.ROLE_DIALER`) ve sistemin arama ekranı yerine kendi `InCallService`'ini kullanır. Gelen arama ekranını değiştirip tek butonla açmanın resmi ve güvenilir yolu budur.

| Dosya | Görev |
|---|---|
| `CallService.kt` | Aramaları takip eder, arama ekranını açar (gerekirse full-screen bildirimle) |
| `CallActivity.kt` | Büyük butonlu arama ekranı (Jetpack Compose) |
| `CallPicker.kt` | Hangi aramanın gösterileceğine karar verir (çalan / süren / beklemede) |
| `ContactLookup.kt` | Numaradan rehberdeki isim ve fotoğrafı bulur |
| `MainActivity.kt` | Kurulum: izinler ve varsayılan telefon uygulaması seçimi |

## Gereksinimler
- Android 10 (API 29) ve üzeri
- Derlemek için: Android Studio (JDK 25 ile test edildi), AGP 9.5, Gradle 9.9, Kotlin 2.4

## Derleme ve test
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

Emülatörde gelen arama denemek için:
```powershell
adb emu gsm call 5551112233
```

## Telefona kurulum
1. APK'yı telefona atıp yükleyin (bilinmeyen kaynaklara izin verin).
2. Uygulamayı açın; kurulum ekranı eksik adımları sırayla gösterir:
   - *varsayılan telefon uygulaması* seçimi,
   - rehber, arama ve bildirim izinleri,
   - (Android 14+) tam ekran bildirim izni,
   - (Xiaomi / Poco / Redmi) **"Kilit ekranında göster"** ve **"Arka planda çalışırken açılır pencereler"** izinleri — bunlar açılmazsa kilitliyken arama ekranı gelmez, sadece bildirim düşer.
3. Kurulum bitince uygulama simgesi bir şey göstermeden kapanır.

Ekran telefonun açık / koyu temasını izler; butonlar alttaki gezinme tuşlarının üstünde kalır.

## Bilinen sınırlar
- Tuş takımı ve arama geçmişi yok; giden aramalar Rehber uygulamasından yapılır (görüşme ekranı yine bu uygulamanınkidir).
- Operatörde *arama bekletme* kapalıysa ikinci arama telefona hiç ulaşmaz.
- Görüşme sürerken ikinci arama ve rehber fotoğrafı yalnızca gerçek cihazda test edilebilir (emülatörün modemi ikinci aramayı iletmiyor).
