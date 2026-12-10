# TaskFlow API — Rest Assured Otomatik Regresyon Test Projesi

> **Yazılım Test Mühendisliği Vize Proje Ödevi**  
> **Hazırlayan:** Doğukan Kaya (`24118014`)  
> Java 21, Maven, JUnit 5 ve Rest Assured kullanılarak geliştirilmiş tam otomatik REST API regresyon test çerçevesi ve gömülü TaskFlow REST servisi.

---

## Projenin Amacı ve Karşılanan Gereksinimler

| Ödev Gereksinimi | Projede Karşılanma Şekli |
| :--- | :--- |
| **Java / Maven / JUnit / Rest Assured** | Java 21, Maven, JUnit 5 (Jupiter) ve Rest Assured 5.5.0 kullanıldı. |
| **Kendi Servisi / Örnek Servis** | Harici servis kesintilerinden etkilenmemek için gömülü **TaskFlow REST API** (`TaskFlowServer`) geliştirildi; ayrıca `-DbaseUrl=...` ile harici ortamlara da yönlendirilebilir. |
| **GET ve POST Örnekleri + Request Body** | `GET /api/health`, `GET /api/tasks`, `GET /api/tasks/{id}`, `POST /api/auth/login` (JSON body) ve `POST /api/tasks` (POJO JSON body), ayrıca `PUT`, `PATCH` ve `DELETE` senaryoları yazıldı. |
| **Status Code Kontrolü** | `200 OK`, `201 Created`, `204 No Content`, `400 Bad Request`, `401 Unauthorized`, `404 Not Found` doğrulamaları yapıldı. |
| **Response Body Kontrolü** | Hamcrest matcher'ları, Jackson POJO deserialization (`assertEquals`) ve JSON Schema sözleşme doğrulaması (`matchesJsonSchemaInClasspath`) eklendi. |
| **X Süre Altında Cevap Kontrolü** | Tüm isteklerde `time(lessThan(maxResponseTimeMs))` ve merkezi `ResponseSpecification` ile SLA (varsayılan `< 2000 ms`) kontrolü uygulandı. |
| **Otomatik Regresyon Pratikleri** | `BaseApiTest`, `TaskApiClient` (Service Object), `TaskDataFactory`, `ConfigManager`, `@Tag("smoke")` / `@Tag("regression")`, ExtentReports HTML raporu ve GitHub Actions CI/CD eklendi. |
| **Sunum Dosyası** | `presentation/Yapay_Zeka_Destekli_Yazilim_Test_Muhendisligi.pptx` repo içerisine eklendi. |

---

## Proje Mimarisi

```text
rest-assured-regression-suite/
├── .github/workflows/regression-tests.yml   # Otomatik CI/CD test koşumu
├── presentation/
│   └── Yapay_Zeka_Destekli_Yazilim_Test_Muhendisligi.pptx
├── docs/
│   └── SUNUM_KONUSMA_NOTLARI.md             # Canlı demo ve sunum rehberi
├── src/main/java/com/taskflow/api/
│   ├── model/                               # Task, CreateTaskRequest, LoginRequest, ErrorResponse...
│   └── server/TaskFlowServer.java           # Gömülü REST API servisi (HttpServer + Jackson)
├── src/test/java/com/taskflow/tests/
│   ├── base/BaseApiTest.java                # Sunucu yaşam döngüsü, RestAssured Spec & Auth
│   ├── client/TaskApiClient.java            # Service Object / API istemci katmanı
│   ├── config/ConfigManager.java            # config.properties ve -D parametre yönetimi
│   ├── data/TaskDataFactory.java            # İzole test verisi üreticisi
│   ├── reporting/ExtentReportExtension.java # Otomatik HTML rapor üreticisi
│   └── suite/
│       ├── HealthAndAuthRegressionTest.java
│       ├── TaskGetRegressionTest.java
│       └── TaskPostAndLifecycleRegressionTest.java
└── src/test/resources/
    ├── config.properties
    └── schemas/                             # JSON Schema sözleşme dosyaları
```

---

## Kurulum ve Çalıştırma

### Ön Koşullar
* **Java JDK 21** (`java -version`)
* **Apache Maven 3.9+** (`mvn -version`)

### Tüm Regresyon Testlerini Çalıştırma
```bash
mvn clean test
```

### Sadece Smoke Testlerini Çalıştırma
```bash
mvn test -Dgroups=smoke
```

### Özel SLA Süresi veya Harici URL ile Çalıştırma
```bash
mvn test -DmaxResponseTimeMs=1500
mvn test -DbaseUrl=http://localhost:8080
```

### REST API Servisini Tek Başına Ayağa Kaldırma (İsteğe Bağlı Demo)
```bash
mvn compile exec:java
```
Servis varsayılan olarak `http://127.0.0.1:8080` adresinde başlar.

### Test Raporunu Görüntüleme
Testler çalıştıktan sonra şu HTML rapor otomatik olarak oluşturulur:
* `target/reports/regression-report.html`
