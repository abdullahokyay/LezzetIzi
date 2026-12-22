# ☕ Lezzetİzi

**Lezzetİzi**, kullanıcıların keşfettikleri kafe, restoran ve sokak lezzetlerini kaydedip puanlayabildiği, fotoğraf ve konum ekleyerek kişisel bir lezzet defteri oluşturabildiği ve diğer gurme kullanıcılarla paylaşabildiği modern bir Android uygulamasıdır.

---

## ✨ Öne Çıkan Özellikler

* **Keşfet Akışı (Topluluk):** Diğer kullanıcıların paylaştığı mekanları görüntüleme, beğenme, yorum yapma ve tek dokunuşla kendi defterine (`Gidilecekler`) kaydetme.
* **Kişisel Lezzet Defteri (Offline-First):** Room Database ile çevrimdışı çalışan, **Gittiklerim** ve **Gidilecekler** olarak filtrelenebilen kişisel mekan arşivi.
* **Doğrudan Kamera & Çoklu Galeri:** Mekan eklerken veya düzenlerken uygulama içinden doğrudan kamera ile fotoğraf çekme veya galeriden 4 adede kadar fotoğraf seçme.
* **Akıllı Arama, Filtreleme & Sıralama:** Kategoriye göre filtreleme, mekan/semt/lezzet araması ve En Yeni, En Yüksek Puan, En Uygun Fiyat, En Çok Beğeni sıralaması.
* **Konum & Yol Tarifi:** Tek dokunuşla bulunduğun semt/şehri otomatik alma ve mekanları Google Haritalar'da açma.
* **Profil & İstatistikler:** Gidilen/gidilecek mekan sayısı, ortalama puan, alınan beğeni, favori keşif bölgesi, kategori dağılım grafiği ve rozetler.
* **Açık & Koyu Tema (Dark Mode):** Espresso & Amber renk paletiyle sistem temasına tam uyumlu Material 3 arayüzü.
* **Modern Açılış Ekranı:** Android 12+ `core-splashscreen` API'si ile hızlı ve akıcı başlangıç.
* **Güvenli Kimlik Doğrulama:** Firebase Authentication ile e-posta/şifre girişi, kayıt ve şifre sıfırlama desteği.

---

## 📱 Ekran Görüntüleri

| Açılış | Giriş / Kayıt | Keşfet (Açık Tema) | Keşfet (Koyu Tema) |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/01_splash.png" width="200"/> | <img src="screenshots/02_auth.png" width="200"/> | <img src="screenshots/03_feed_light.png" width="200"/> | <img src="screenshots/04_feed_dark.png" width="200"/> |

| Defterim | Profil & İstatistikler | Mekan Ekle |
| :---: | :---: | :---: |
| <img src="screenshots/05_notebook.png" width="200"/> | <img src="screenshots/06_profile.png" width="200"/> | <img src="screenshots/07_add_place.png" width="200"/> |

---

## 🛠️ Kullanılan Teknolojiler

* **Dil:** Kotlin
* **UI:** Jetpack Compose, Material Design 3
* **Mimari:** MVVM, StateFlow, Coroutines
* **Yerel Veritabanı:** Room Database
* **Bulut & Kimlik Doğrulama:** Firebase Authentication, Cloud Firestore
* **Görsel İşleme:** Coil, Base64 sıkıştırma & tam ekran yakınlaştırma
* **Kamera & Dosya:** ActivityResultContracts, FileProvider
* **Açılış Ekranı:** AndroidX Core SplashScreen API

---

## 🚀 Kurulum

1. Bu repoyu klonlayın:
   ```bash
   git clone https://github.com/abdullahokyay/LezzetIzi.git