# CARA-Opt: Kaos Mühendisliği Destekli Kök Neden Analizi ve Uyarlanır Dayanıklılık Optimizasyonu
## Java 17 & Spring Boot 3 Mikroservis Laboratuvarı

TÜBİTAK 2209-A programı kapsamında geliştirilen **CARA-Opt** projesinin **%100 Java 17 & Spring Boot 3** tabanlı mikroservis ve Saga orkestrasyon ortamıdır.

---

## 🏛 Mimari Yapı (Database per Service)

| Servis | Port | Modül | Test Sınıfı | Açıklama |
|---|---|---|---|---|
| **Product Service** | `8001` | `service-product` | `ProductContractTest` | Ürün kataloğu ve sözleşme testleri |
| **Cart Service** | `8002` | `service-cart` | `CartContractTest` | Sepet yönetimi ve sepet tutarı testleri |
| **Inventory Service** | `8003` | `service-inventory` | `InventoryContractTest` | Atomik stok rezervasyonu ve telafi testleri |
| **Payment Service** | `8004` | `service-payment` | `PaymentContractTest` | İdempotans denetimli tahsilat ve hata simülasyonu testleri |
| **Order Service** | `8005` | `service-order` | `OrderContractTest`, `OrderSagaOrchestrationAndInvariantsTest` | Saga Durum Makinesi ve Transactional Outbox değişmezlik testleri |

---

## 🚀 Derleme ve Testleri Çalıştırma

### 1. Tüm Testleri Maven ile Çalıştırma
Projedeki tüm API sözleşme, telafi ve Saga değişmezlik testleri **saf Java (JUnit 5)** ile yazılmıştır:

```bash
./mvnw clean test
```

### 2. Mikroservisleri Canlı Başlatma
5 mikroservisi bağımsız portlarında arka planda başlatmak için:
```bash
./run_services.sh
```
*(Durdurmak için terminalde `Ctrl+C` tuşlamanız yeterlidir).*
