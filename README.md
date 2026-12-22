# Harcama Takip

Spring Boot 3.5 + Java 21 + Gradle, Thymeleaf arayüz, Chart.js grafikler.

## Özellikler
- Harcama girişi: yer, tutar, ödeme tipi (Maximum, QNB, Nakit), kategori, taksit sayısı, tarih
- Taksitler aylara eşit dağıtılır, ilk taksit harcama tarihinin ayına yazılır, kuruş farkı son taksitte
- Nakit her zaman tek parça
- Özet ekranı: ay toplamı, geçen aya göre değişim, ödeme tipine ve kategoriye göre grafikler, 12 aylık dağılım
- Kategori ekleme, yeniden adlandırma, gizleme, silme (harcaması olan kategori silinmez)
- Tek kullanıcılı giriş (form login)

## Yerelde çalıştırma
```bash
# Gradle yüklüyse
gradle bootRun
# ya da IntelliJ IDEA ile klasörü Gradle projesi olarak aç, HarcamaApplication'ı çalıştır
```
http://localhost:8080 adresine git. Varsayılan giriş: `admin` / `degistir`.
Yerelde veriler `./data/harcama` dosyasında (H2) tutulur.

Testler: `gradle test`

## Canlıya alma (Render + PostgreSQL)
1. Projeyi GitHub'a yükle.
2. Ücretsiz bir PostgreSQL aç (Neon veya Supabase). JDBC bağlantı bilgilerini al:
   `jdbc:postgresql://HOST:5432/DBADI?sslmode=require`
   (Supabase'te doğrudan bağlantı IPv6 olabilir, "pooler" bağlantısını kullan.)
3. Render'da New > Web Service > GitHub reposunu seç. Runtime: **Docker**, plan: Free.
4. Environment değişkenleri:

| Değişken | Değer |
|---|---|
| `DB_URL` | JDBC adresi (yukarıdaki) |
| `DB_USER` | veritabanı kullanıcısı |
| `DB_PASSWORD` | veritabanı şifresi |
| `APP_USERNAME` | giriş kullanıcı adın |
| `APP_PASSWORD` | **güçlü** bir şifre |

5. Health check path: `/healthz`
6. Deploy bitince `https://uygulama-adin.onrender.com` adresi HTTPS ile açılır.
   Telefonda tarayıcı menüsünden "Ana ekrana ekle" yap.

Not: Ücretsiz planda 15 dk kullanılmazsa uygulama uyur, ilk açılış yavaş olur.
Dockerfile standart olduğu için Oracle Cloud vb. başka bir yere taşımak kolaydır.
