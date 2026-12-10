# Canlı Sunum ve Demo Rehberi

Bu rehber, derste veya değerlendirme sırasında **sunumunu yaparken ve kodunu canlı çalıştırıp anlatırken** adım adım izleyebileceğin hazır konuşma akışını içerir.

---

## 1. Sunum Akışı (PowerPoint)

Sunum dosyan: `presentation/Yapay_Zeka_Destekli_Yazilim_Test_Muhendisligi.pptx`

* **Slayt 1 (Kapak):** Açmadan önce kendi adını, soyadını ve öğrenci numaranı (ve GitHub linkini) Slayt 1'deki köşeli parantezli alanlara yazmayı unutma.
* **Slayt 2-6 (Teori — Yapay Zeka Destekli Yazılım Test Mühendisliği):**
  * Test Piramidi'nden başla: API katmanının neden en hızlı ve en kararlı regresyon noktası olduğunu vurgula.
  * Yapay Zekanın 4 temel katkısını anlat: **Senaryo/Veri Üretimi**, **Self-Healing**, **Test Impact Analysis (Akıllı Regresyon Seçimi)** ve **Kök Neden Analizi**.
  * **Önemli Puan Kazandıran Nokta (Slayt 6):** "Yapay zeka halüsinasyon üretebilir; bu yüzden *Human-in-the-Loop* yani mühendis denetimi şarttır. Projemizde tüm doğrulamaları deterministik JUnit 5, Rest Assured ve JSON Schema kurallarına bağladık" de.
* **Slayt 7-10 (Proje Mimarisi ve Kod Anlatımı):**
  * Kendi gömülü REST API servisimizi (`TaskFlowServer`) neden yazdığımızı açıkla: *"İnternet veya ücretsiz demo API kısıtlamalarından etkilenmeden her ortamda %100 güvenilir çalışması için."*
  * Ödevdeki **3 zorunlu kontrolü** tek tek göster:
    1. **Status Code** (`statusCode(200)`, `201`, `204`, `400`, `401`, `404`)
    2. **Response Body** (`body(...)` + POJO deserialization + `matchesJsonSchemaInClasspath`)
    3. **X Süre Altı Yanıt (SLA)** (`time(lessThan(maxResponseTimeMs))` ve `slaResponseSpec`)

---

## 2. Canlı Kod Gösterimi ("Kodu Çalıştırıp Nasıl Yazdığını Gösterme")

### Adım A: Kodu IDE'de veya Editörde Göster
Sırasıyla şu 4 dosyayı açıp kısaca anlat:
1. **`pom.xml`**: Java 21, JUnit 5, Rest Assured 5.5, `json-schema-validator`, Jackson ve ExtentReports bağımlılıkları.
2. **`TaskFlowServer.java`**: Test edilen REST API servisi (`GET /api/health`, `POST /api/auth/login`, `GET/POST/PUT/PATCH/DELETE /api/tasks`).
3. **`BaseApiTest.java` & `TaskApiClient.java`**:
   * *"Burada temiz kod ve regresyon testi en iyi pratiklerini uyguladık. URL'leri veya header'ları her testin içine kopyalamak yerine `BaseApiTest` içinde `RequestSpecification` ve `ResponseSpecification` tanımladık; endpoint çağrılarını `TaskApiClient` sınıfında topladık."*
4. **`TaskGetRegressionTest.java` & `TaskPostAndLifecycleRegressionTest.java`**:
   * Bir **GET** testini göster (`shouldReturnSingleTaskByIdAndDeserializePojo`).
   * Bir **POST (Request Body içeren)** testini göster (`shouldCreateTaskWithJsonRequestBodyAndVerifyPersistence`).
   * `statusCode`, `time(lessThan(...))` ve `body(...)` satırlarını özellikle işaret et.

### Adım B: Terminali Aç ve Testleri Canlı Çalıştır
```bash
mvn clean test
```
* Tüm testlerin `PASSED` (0 Failure, 0 Error) olduğunu göster.
* Ardından `target/reports/regression-report.html` dosyasını tarayıcıda açarak görsel **ExtentReports Regresyon Raporunu** göster!

---

## 3. Public GitHub Reposu Oluşturma ve Yükleme Adımları

1. [github.com](https://github.com) üzerinde **New Repository** butonuna tıkla.
2. Repo adını örneğin `rest-assured-regression-suite` yaz ve görünürlüğü **Public** seç. (**Initialize with README** işaretleme, çünkü projede zaten `README.md` var.)
3. Proje klasöründe terminali aç ve şu komutları çalıştır:
   ```bash
   git init
   git add .
   git commit -m "feat: TaskFlow REST API ve Rest Assured regresyon test projesi eklendi"
   git branch -M main
   git remote add origin https://github.com/<KULLANICI-ADIN>/rest-assured-regression-suite.git
   git push -u origin main
   ```
4. GitHub'da **Actions** sekmesine tıklayarak yüklediğin projenin bulutta otomatik olarak `mvn clean test` ile geçip yeşil tik aldığını da hocana gösterebilirsin!
5. Ödev teslim formuna GitHub **Public Repo URL**'sini yapıştır. (Sunum `.pptx` dosyası `presentation/` klasöründe reponun içinde zaten yer almaktadır.)
