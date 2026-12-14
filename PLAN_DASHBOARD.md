# CARA-Opt: Kaos Mühendisliği Destekli Kök Neden Analizi ve Uyarlanır Dayanıklılık Optimizasyonu
## 2. Aşama: Kaos Enjeksiyonu, Denetleyici ve Canlı Dashboard Mimarisi

Bu belge, TÜBİTAK 2209-A başvurusundaki CARA-Opt projesinin **İş Paketi 2 (Kaos Enjeksiyonu & Telemetri)** ve denetleyici karar döngüsünü canlı olarak görselleştiren **Web Dashboard** mimarisini ve uygulama adımlarını içerir.

---

## 1. Dashboard ve Denetleyici Mimarisi (`service-dashboard` - Port 8080)

Dashboard, mikroservis ekosistemine dışarıdan bağlanan ve aşağıdaki yetenekleri barındıran merkezi bir yönetim ve izleme merkezidir:

```
+-----------------------------------------------------------------------------------------------+
|                                    CARA-Opt DASHBOARD (Port 8080)                            |
+-----------------------------------------------------------------------------------------------+
|                                                                                               |
| 1. Canlı Topoloji & Sağlık:      5 Mikroservisin (8001-8005) anlık canlılık ve yanıt süreleri|
| 2. Kaos Enjeksiyon Motoru:       F0 - F7 Hata senaryolarını tek tıkla tetikleme ve geri alma |
| 3. Sentetik Yük Üreteci:         25, 50, 100 istek/sn profillerinde canlı sipariş trafiği     |
| 4. Değişmezlik Monitörü:         Sıfır mükerrer ödeme, sıfır kayıp sipariş, stok korunumu    |
| 5. CARA-Opt Karar Döngüsü:       Kök neden sıralaması S(v), Güven kapısı (q >= tau_q),       |
|                                  NSGA-II maliyet fonksiyonu J(a) ve seçilen eylem dökümü     |
| 6. Pareto Cephesi Grafiği:       Kurtarma süresi, gecikme ve maliyet ödünleşim görselleştirmesi|
+-----------------------------------------------------------------------------------------------+
```

---

## 2. Desteklenen Kaos Senaryoları (F0 - F7 Hata Matrisi)

- **F0: Sağlıklı Temel (Baseline):** Hata yok, 25/50/100 istek/sn normal trafik.
- **F1: Tek Ödeme Kopyasını Durdurma:** Ödeme servisinde geçici arıza simülasyonu.
- **F2: Tüm Ödeme Kopyalarını Durdurma:** Ödeme servisinin tamamen erişilemez kılınması (`503 Service Unavailable`).
- **F3: Ağ Gecikmesi (Network Latency):** 100ms, 300ms, 500ms enjekte edilen gecikme.
- **F4: Paket Kaybı (Timeout Simülasyonu):** `HTTP 504 Gateway Timeout` üreten çağrılar.
- **F5: CPU Çekişmesi / Yüksek Yük:** Patlamalı isteklerle servisi zorlama.
- **F6: Veritabanı / Stok İzolasyonu:** Stok servisinde geçici rezervasyon reddi.
- **F7: Birleşik Hata:** Eşzamanlı ağ gecikmesi + ödeme hatası.

---

## 3. CARA-Opt Karar Döngüsü (Şekil 1 Uygulaması)

1. Telemetri penceresinden anomaliler ($Z_{lat}, Z_{err}$) toplanır.
2. Aday servisler için $S(v)$ skoru ve kalibre güven $q$ hesaplanır.
3. $q \ge \tau_q$ (örn. 0.80) ve $|C| = 1$ ise eylem değerlendirmesine geçilir; değilse sadece kanıt toplanır.
4. Sert kısıtları (idempotans, geri alınabilirlik) sağlayan eylemler ($A_u$) süzülür.
5. $J(a) = \alpha L + \beta E + \gamma C + \delta T + \epsilon B$ hesaplanır; $a^* = \text{argmin } J(a)$ seçilir.
6. Kazanç $\Delta J \ge \tau_f$ ise eylem uygulanır ve değişmez denetimi yapılır.
