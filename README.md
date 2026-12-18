TradingView alternatifi: Borsa İstanbul için canlı veri, gelişmiş grafikler ve indikatör tarayıcı. BIST hisselerini takip edin, indikatörlerinizi çalıştırın, tek tıkla tüm piyasayı tarayın.

# YeşilEkran-ZM — Android APK (bilgisayar gerektirmez)

Veri bağlantısı için #matriks-wrapper adlı github projesinden yararlanılmıştır, proje 
tarafıma ait değildir. İncelemek için: https://github.com/abdilaka/matriks-wrapper

> **Sorumluluk Reddi / Disclaimer**
>
> Bu kütüphane yalnızca kişisel kullanım ve eğitim amaçlıdır. Resmi bir
> API değildir; Matriks Bilgi Dağıtım Hizmetleri veya Ziraat Yatırım ile
> bir ilişkisi ya da onayı yoktur. Erişilen veriler Borsa İstanbul ve
> ilgili veri sağlayıcısına aittir. Ticari kullanım için Borsa İstanbul
> ve veri sağlayıcısından izin almanız gerekebilir. Kütüphaneyi yalnızca
> kendi lisanslı hesabınızla kullanın.
>
> This library is for personal and educational use only. It is not an
> official API and has no affiliation with or endorsement from Matriks
> Bilgi Dağıtım Hizmetleri or Ziraat Yatırım. The data accessed belongs
> to Borsa Istanbul and the relevant data vendor. Commercial use may
> require permission from Borsa Istanbul and the data vendor. Use it
> only with your own licensed account.


<img width="2400" height="3240" alt="Android" src="https://github.com/user-attachments/assets/e921419c-e8ad-4403-93d4-7dd627981876" />

Uygulamanın tamamı APK'nın içinde çalışır: arayüz, Pine Script ortamı ve Matriks veri köprüsü.
Matriks bağlantısı için kullanılan Python kodu (`pinechart_server.py`, `matriks_bridge.py`, `matriks_wrapper`)
[Chaquopy](https://chaquo.com/chaquopy/) ile telefonda çalışır. Tek fark giriş ekranıdır: bilgisayardaki
Playwright/Chromium yerine uygulamanın kendi giriş penceresi açılır (müşteri no, şifre, captcha ve SMS kodu
orada girilir; oturum yalnızca uygulamanın özel klasöründe saklanır).

## APK'yı derleme
1. Bu klasörün **içeriğini** GitHub'da yeni bir depoya yükleyin (`.github`, `android`, `scripts`, `source` kökte olmalı).
2. Depoda **Actions → APK Derle → Run workflow** (veya `main` dalına push).
3. Bitince (≈10 dk) çalışmanın sayfasında **Artifacts → YesilEkran-ZM-apk** içinden `YesilEkran-ZM.apk`'yı indirin ve telefona kurun.
4. Etiket (`v1.0` gibi) atarsanız APK ayrıca **Releases** sayfasına eklenir.

Derleme hata verirse Actions sayfasındaki günlüğü (log) paylaşın.

## Uygulamayı güncelleme
`source/` klasöründeki dosyalar sizin kaynak dosyalarınızdır (`YesilEkran-ZM.html`, `pinechart_server.py`,
`matriks_bridge.py`, `matriks_wrapper/`). Bunları değiştirip push etmeniz yeterlidir; `scripts/prepare.py`
derleme sırasında Android projesine yerleştirir.

## Aynı imzayla güncelleme (önemli)
Anahtar deposu tanımlamazsanız APK **debug** olarak derlenir ve imza her derlemede değişir; yeni APK eskisinin
üstüne kurulamaz. Kalıcı imza için bir kez:

```
keytool -genkeypair -v -keystore release.jks -alias yesilekranzm -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks
```
Depo → Settings → Secrets and variables → Actions: `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`.
`release.jks` dosyasını saklayın, depoya yüklemeyin.

## Notlar
- Dışa aktarılan dosyalar (.pine, tarama .txt, grafik PNG) Android paylaşım menüsünü açar.
- Geri tuşu uygulamayı kapatmaz, arka plana alır. Uygulama arka planda uzun süre kalırsa Android canlı akışı
  durdurabilir; uygulamaya dönünce bağlantı yeniden kurulur.
- `matriks_symbols.json` ilk açılışta sembol listesini hızlı yüklemek için tohum olarak paketlenir.
- `.env` (müşteri no/şifre) artık gerekmez ve depoya **yüklenmemelidir**; bu pakete eklenmedi.

## Arka plan alarmları ve mobil veri

Uygulama arka plana geçince Matriks'e açık tüm abonelikler (izleme listesi, grafik, son semboller) bırakılır; alarm yoksa arka planda veri çekilmez.
Arka plan alarmı için **kalıcı servis, sabit bildirim ve "kısıtlanmamış pil" izni yoktur**. Uygulama arka plana geçince Android'in `AlarmManager`'ı
belirli aralıklarla uygulamayı kısa süre uyandırır: Matriks'e bağlanır, yalnızca alarm sembollerinin fiyatını okur, bağlantıyı kapatır ve
alarm koşulu oluşmuşsa bildirim gönderir. Kontroller arasında hiçbir şey çalışmaz. Alarm durumu `alarm_state.json` dosyasında saklanır;
cihaz yeniden başlayınca ya da uygulama güncellenince plan otomatik kurulur.
Ayarlar (dişli): **Arka plan alarmı** (aç/kapat) ve **Arka plan kontrol sıklığı** (1 dk / 5 dk varsayılan / 15 dk).
**Pil koruması:** şarjda değilken pil %15 veya altındaysa ya da Pil Tasarrufu açıksa aralık otomatik en az 15 dk olur.
**Sınır:** Android, pil optimizasyonundan muaf olmayan uygulamalarda ekran uzun süre kapalı/cihaz hareketsizken (Doze) ve nadir kullanılan
uygulamalarda alarmları geciktirebilir (dakikalar, bazen daha fazla). Fiyat alarmları bu yüzden "en kısa sürede" çalışır, saniyesinde değil.
