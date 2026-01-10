# EcoChain API Servisi - Teknik Proje Dokümantasyonu

**Hazırlayan:** Fuat Gündüz (191180043)
**Versiyon:** 1.0.0
**Tarih:** 10 Ocak 2026

## Proje Özeti (Project Overview)

**EcoChain**, tedarik zinciri sürdürülebilirliği ve karbon ayak izi takibi için geliştirilmiş dağıtık, ölçeklenebilir bir **RESTful Web Servisidir**.

Küresel iklim değişikliği düzenlemeleri (AB'nin Sınırda Karbon Düzenleme Mekanizması - CBAM gibi) artık karbon muhasebesini gönüllülük esasından yasal bir zorunluluğa dönüştürmüştür. Ancak, şirketlerin toplam emisyonlarının %75-95'ini oluşturan **Kapsam 3 (Scope 3)** emisyonlarını (dolaylı emisyonlar) ölçmek büyük bir veri mühendisliği problemidir.

Mevcut piyasa çözümleri genellikle KOBİ'lerin (SME) ve lojistik sağlayıcıların erişemeyeceği kadar pahalı, monolitik ve kapalı sistemlerdir. EcoChain bu problemi çözmek için:
*   Farklı emisyon faktörü veritabanlarını (EPA, Ademe, GLEC) tek bir standartta toplar.
*   Aktivite tabanlı verileri (kargo ağırlığı, mesafe vb.) doğrulanabilir CO2 metriklerine dönüştürür.
*   Dağıtık bir mimari sunarak yazılım entegratörlerinin ve KOBİ'lerin kendi sistemlerine kolayca entegre olmalarını sağlar.

RESTful API yaklaşımının seçilme nedeni, platform bağımsızlığı, hafif veri değişimi (JSON) ve modern web uygulamalarıyla kolay entegrasyon sağlamasıdır.

## Sistem Mimarisi (System Architecture)

EcoChain, "İlgilerin Ayrımı" (Separation of Concerns) prensibine dayalı modern bir **Mikroservis Mimarisi** üzerine inşa edilmiştir.

*   **API Gateway (Spring Cloud Gateway):** Tüm dış istekleri karşılayan tek giriş noktasıdır. Yük dengeleme (Load Balancing) ve yönlendirme (Routing) işlemlerini yapar.
*   **Service Discovery (Netflix Eureka):** Mikroservislerin birbirlerinin IP ve port bilgilerini bilmeden dinamik olarak iletişim kurmasını sağlar.
*   **Merkezi Konfigürasyon (Config Server):** Tüm servislerin ayarlarını tek bir noktadan yönetir, yeniden başlatmaya gerek kalmadan konfigürasyon değişimine izin verir.
*   **Kimlik Doğrulama Servisi (Auth Service):** Merkezi kimlik yönetimi ve yetkilendirme sağlar.
*   **İş Servisleri:** User, Calculation, Emission Factor ve Reporting servisleri kendi veritabanlarına sahip bağımsız birimlerdir.

Bu mimari **Ölçeklenebilirdir** çünkü yoğun yük altında olan bir servis (örn. Hesaplama Servisi) tek başına çoğaltılabilir. **Hata Toleranslıdır (Fault-Tolerant)** çünkü bir servisin çökmesi tüm sistemin durmasına neden olmaz; Resilience4j devre kesiciler (circuit breakers) hatayı izole eder.

## Kullanılan Teknolojiler (Technologies Used)

### Backend Framework
*   **Java 17 & Spring Boot 3.2:** Projenin temel çatısıdır. Kurumsal seviyede güvenilirlik, geniş ekosistem desteği ve mikroservis uyumluluğu nedeniyle seçilmiştir.

### Veritabanları
*   **PostgreSQL:** İlişkisel verilerin (Kullanıcılar, Projeler, İşlem Kayıtları) tutulması için kullanılır. ACID özellikleri sayesinde veri bütünlüğünü garanti eder.
*   **MongoDB:** Emisyon faktörleri gibi değişken şemaya sahip, yapısal olmayan çevresel verilerin saklanması için kullanılır. Yüksek okuma hızı ve esnekliği nedeniyle tercih edilmiştir.
*   **Redis:** Sık erişilen API sorgularını (örn. "Almanya 2024 elektrik emisyon faktörü") önbelleğe alarak (caching) sistem performansını artırmak için kullanılır.

### Kimlik Doğrulama ve Güvenlik
*   **OAuth2 & JWT (JSON Web Token):** Durumsuz (stateless) kimlik doğrulama standardıdır. Her istekte sunucuya oturum sormak yerine, imzalı bir token ile yetki kontrolü yapılır.
*   **Keycloak:** Açık kaynaklı bir Kimlik ve Erişim Yönetimi (IAM) çözümüdür. Kullanıcı yönetimi, rol atama ve token üretimi işlemlerini güvenli bir şekilde yönetmek için kullanılmıştır.

### Dayanıklılık ve İzleme (Resilience & Monitoring)
*   **Resilience4j:** Dış servislere yapılan çağrılarda hata olduğunda (örn. veritabanı yanıt vermezse) sistemin kilitlenmesini önlemek için "Circuit Breaker" deseni uygular.
*   **Zipkin & Micrometer:** Dağıtık izleme (Distributed Tracing) sağlar. Bir isteğin hangi mikroservislerden geçtiğini ve nerede yavaşladığını görselleştirir.

### Konteynerizasyon
*   **Docker:** Tüm servisler ve bağımlılıkları (DB, Redis vb.) konteyner haline getirilmiştir. Bu sayede "benim makinemde çalışıyordu" sorunu ortadan kalkar ve bulut bağımsız (cloud-agnostic) bir dağıtım imkanı sunar.

## API Tasarımına Genel Bakış (API Design Overview)

EcoChain API, endüstri standardı **REST (Representational State Transfer)** prensiplerine tam uyumludur.

*   **Kaynak Odaklı:** URL'ler eylemleri değil, kaynakları temsil eder (örn. `/api/calculate` yerine `/api/factors`).
*   **JSON Formatı:** Tüm istek ve yanıt gövdeleri JSON formatındadır.
*   **HTTP Fiilleri:** Standart metotlar anlamlarına uygun kullanılır:
    *   `GET`: Veri okuma
    *   `POST`: Veri oluşturma
    *   `PUT`: Veri güncelleme
    *   `DELETE`: Veri silme
*   **Durum Kodları:** Başarı için 200/201, hatalar için 400/401/404/500 gibi standart kodlar döner.

**Güvenlik Akışı:** İstemci önce `/login` endpoint'inden bir **JWT Access Token** alır. Sonraki tüm isteklerde bu token'ı `Authorization: Bearer <token>` başlığı (header) ile gönderir. Sistem, **RBAC (Rol Tabanlı Erişim Kontrolü)** ile kullanıcının Admin mi yoksa Standart Kullanıcı mı olduğunu token içindeki veriden (claims) anlar.

## API Uç Noktaları Özeti (API Endpoints Summary)

### Kimlik Doğrulama (Authentication)
*   Kullanıcı kaydı, girişi ve token yenileme işlemlerini yönetir. Güvenliğin giriş kapısıdır.

### Kullanıcı Yönetimi (User Management)
*   Kullanıcı profillerini ve tercihlerini (örn. kg/lb birim seçimi) yönetir.

### Emisyon Faktörleri (Emission Factors)
*   Sistemin kalbidir. EPA, Ademe gibi kaynaklardan gelen binlerce emisyon verisini sorgulamayı sağlar (Bölge, Yıl, Kategori filtreleri ile).

### Hesaplama Servisleri (Calculation Services)
*   Aktivite verilerini (km, ton, kWh) CO2 eşdeğerine çevirir. Lojistik, Enerji ve Harcama bazlı hesaplama modülleri içerir.
*   **Batch İşlem:** Toplu veri setlerini tek seferde hesaplamak için optimize edilmiş uç noktalar sunar.

### Proje ve Raporlama (Project & Reporting)
*   Hesaplamaların kaydedildiği projeleri yönetir. Toplam karbon ayak izi istatistiklerini hesaplar ve rapor çıktısı (CSV/PDF) üretir.

## Postman ile API Nasıl Test Edilir?

API'yi test etmek için aşağıdaki adımları sırasıyla uygulayınız:

### 1. Hazırlık
*   Postman uygulamasını açın.
*   Yeni bir **Collection** oluşturun (Adı: "EcoChain API").
*   Bir **Environment** oluşturun (Adı: "EcoChain Local").
*   Environment içine `base_url` değişkeni ekleyin ve değerini `http://localhost:8080` (API Gateway) yapın.

### 2. Kimlik Doğrulama (Login)
1.  Yeni bir istek (Request) oluşturun: `POST {{base_url}}/api/auth/register`
2.  Body sekmesine gidin, "raw" ve "JSON" seçin. Geçerli bir kullanıcı bilgisi girip gönderin.
3.  Kayıt olduktan sonra yeni bir istek oluşturun: `POST {{base_url}}/api/auth/login`
4.  Body kısmına kayıt olduğunuz kullanıcı adı ve şifreyi girin.
5.  Dönen yanıttaki `accessToken` değerini kopyalayın.

### 3. Token'ı Kaydetme ve Yetkilendirme
*   Kopyaladığınız token'ı Environment değişkenlerine `jwt_token` adıyla ekleyin.
*   Collection ayarlarına gidin -> **Authorization** sekmesi.
*   Type: **Bearer Token** seçin.
*   Token alanına `{{jwt_token}}` yazın.
*   Artık bu koleksiyon altındaki tüm istekler otomatik olarak yetkilendirilecektir.

### 4. Test Akışları
*   **Faktör Sorgulama:** `GET {{base_url}}/api/factors?region=US&category=Transport` isteği ile veri çekin. 401 hatası alırsanız token'ınızın süresi dolmuş demektir, tekrar login olun.
*   **Hesaplama:** `POST {{base_url}}/api/calculate/logistics` servisine yük ve mesafe bilgisi gönderip sonucu doğrulayın.
*   **İstatistik:** `GET {{base_url}}/api/projects/{id}/stats` ile projenizin toplam emisyonunu görüntüleyin.

### 5. Hata Ayıklama
*   **401 Unauthorized:** Token hatalı veya süresi dolmuş. `/login` yapıp yenisini alın.
*   **403 Forbidden:** Yetkiniz olmayan bir işlem (örn. Admin endpoint'i) deniyorsunuz.
*   **503 Service Unavailable:** İlgili mikroservis (örn. Calculation Service) henüz ayağa kalkmamış olabilir. Docker loglarını kontrol edin.

## Örnek API İstekleri (Example API Requests)

### 1. Giriş İsteği (Login)
**Endpoint:** `POST /api/auth/login`

```json
{
  "username": "lojistik_muduru",
  "password": "securePassword123"
}
```

### 2. Lojistik Emisyon Hesaplama
**Endpoint:** `POST /api/calculate/logistics`
**Header:** `Authorization: Bearer <token>`

```json
{
  "weight": 1500.5,
  "weightUnit": "kg",
  "distance": 850,
  "distanceUnit": "km",
  "transportMode": "road",
  "vehicleType": "heavy_goods_vehicle"
}
```

### 3. Yeni Emisyon Faktörü Ekleme (Sadece Admin - Korumalı)
**Endpoint:** `POST /api/factors`
**Header:** `Authorization: Bearer <token>`

```json
{
  "factorName": "Industrial Steel Production",
  "categoryCode": "MATERIALS",
  "dataSource": "EPA_2024",
  "factorValue": 1.85,
  "unitNumerator": "kg_co2e",
  "unitDenominator": "kg_product",
  "region": "US"
}
```

## Ölçeklenebilirlik ve Dağıtık Yapı (Scalability & Distributed Computing)

*   **Yatay Ölçekleme (Horizontal Scaling):** Sistem mikroservis yapısında olduğu için, yoğun talep gören servislerden (örn. Calculation Service) birden fazla kopya (instance) aynı anda çalıştırılabilir. API Gateway gelen trafiği bu kopyalar arasında dağıtır.
*   **Durumsuz (Stateless) Servisler:** Servisler kullanıcı oturum bilgisini hafızalarında tutmaz (JWT kullanılır). Bu, herhangi bir isteğin herhangi bir sunucu kopyası tarafından işlenebilmesini sağlar ve ölçeklemeyi kolaylaştırır.
*   **Önbellekleme (Caching):** Redis kullanımı sayesinde veritabanı üzerindeki yük azaltılır ve yanıt süreleri milisaniyeler seviyesine iner.
*   **Hata Toleransı (Fault Tolerance):** Bir dış veri kaynağı (API) yanıt vermezse, sistem tüm isteği reddetmek yerine varsayılan değerler veya önbellekteki verilerle çalışmaya devam eder (Circuit Breaker prensibi).

## Sonuç (Conclusion)

EcoChain projesi, modern dağıtık sistemler prensipleri kullanılarak, günümüzün en kritik problemlerinden biri olan karbon ayak izi takibi için geliştirilmiş profesyonel bir çözümdür. 

**Akademik Değeri:** Mikroservisler, veri tutarlılığı, dağıtık izleme ve güvenlik konularında teorik bilgilerin pratik bir uygulamasıdır.
**Gerçek Dünya Değeri:** KOBİ'ler için erişilebilir, şeffaf ve entegre edilebilir bir altyapı sunarak "Yeşil Mutabakat" uyum sürecini demokratize eder.

**Gelecek Geliştirmeler:**
*   Yapay zeka ile anomali tespiti (hatalı emisyon verilerini yakalama).
*   Blockchain entegrasyonu ile emisyon kayıtlarının değiştirilemezliğinin sağlanması.
*   Daha fazla dış veri kaynağının sisteme dahil edilmesi.
