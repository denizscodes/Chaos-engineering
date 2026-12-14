# CARA-Opt: Kaos Mühendisliği Destekli Kök Neden Analizi ve Uyarlanır Dayanıklılık Optimizasyonu
## Java Tabanlı 1. Aşama (İP1) Mimari ve Doğrulama Raporu

Bu belge, TÜBİTAK 2209-A başvurusunda yer alan CARA-Opt projesinin **İş Paketi 1 (İP1: Çoğaltılmış mikroservis e-ticaret laboratuvarı ve sipariş-ödeme iş akışı)** gereksinimlerinin **Java 17 & Spring Boot 3** mimarisi ve **JUnit 5 / Spring Boot Test** test paketiyle hayata geçirilmesi ve doğrulama sonuçlarını içerir.

---

## 1. Mimari Tasarım ve Servisler (Database per Service)

Sistem, bağımsız portlarda çalışan ve kendi veri deposunu yöneten **5 bağımsız Java Spring Boot mikroservisinden** oluşur:

| Servis Adı | Port | Modül / Paket | Yerel Java Test Sınıfı |
|---|---|---|---|
| **Product Service** | `8001` | `service-product` | `ProductContractTest.java` (6 Test) |
| **Cart Service** | `8002` | `service-cart` | `CartContractTest.java` (5 Test) |
| **Inventory Service** | `8003` | `service-inventory` | `InventoryContractTest.java` (5 Test) |
| **Payment Service** | `8004` | `service-payment` | `PaymentContractTest.java` (4 Test) |
| **Order Service** | `8005` | `service-order` | `OrderContractTest.java` + `OrderSagaOrchestrationAndInvariantsTest.java` (8 Test) |

---

## 2. Doğrulama ve Test Sonuçları (Saf Java JUnit 5)

Proje derlemesi ve testleri doğrudan Maven yaşam döngüsü (`./mvnw clean test`) üzerinden çalıştırılmıştır:

```bash
$ ./mvnw clean test
[INFO] ------------------------------------------------------------------------
[INFO] Reactor Summary for CARA-Opt Microservices Parent 1.0.0-SNAPSHOT:
[INFO] 
[INFO] CARA-Opt Microservices Parent ...................... SUCCESS
[INFO] CARA-Opt Common Models & DTOs ...................... SUCCESS
[INFO] Product Microservice ............................... SUCCESS [6/6 Tests Passed]
[INFO] Cart Microservice .................................. SUCCESS [5/5 Tests Passed]
[INFO] Inventory Microservice ............................. SUCCESS [5/5 Tests Passed]
[INFO] Payment Microservice ............................... SUCCESS [4/4 Tests Passed]
[INFO] Order Microservice & Saga Orchestrator ............. SUCCESS [8/8 Tests Passed]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
```

**Sözleşme ve Değişmezlik Testlerinin %100'ü (28/28) saf Java (JUnit 5) ile başarıyla tamamlanmıştır.**
