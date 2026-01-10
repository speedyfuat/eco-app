# EcoChain API Postman Test Rehberi

Bu doküman, EcoChain projesindeki tüm (**17 adet**) API uç noktasını Postman aracı ile nasıl test edeceğinizi adım adım açıklar.

## 1. Hazırlık ve Kurulum

### Ortam (Environment) Ayarları
1.  Postman'i açın.
2.  Sol menüden **Environments** sekmesine tıklayın ve **+** ile yeni bir ortam oluşturun (Adı: `EcoChain Local`).
3.  Aşağıdaki değişkeni ekleyin:
    *   **Variable:** `base_url`
    *   **Initial Value:** `http://localhost:8080`
    *   **Current Value:** `http://localhost:8080`
4.  Kaydedin (Save) ve sağ üst köşedeki ortam seçicisinden `EcoChain Local`'i seçin.

### Yetkilendirme (Authorization) Ayarları
Testlerin çoğunda JWT token gereklidir.
1.  Yeni bir **Collection** oluşturun (Adı: `EcoChain Complete Tests`).
2.  Collection üzerine tıklayıp **Authorization** sekmesine gidin.
3.  **Type:** `Bearer Token` seçin.
4.  **Token** alanına: `{{jwt_token}}` yazın.
5.  Kaydedin.

---

## 2. API Test Adımları

Aşağıdaki istekleri sırasıyla oluşturup çalıştırın.

### Bölüm 1: Kimlik Doğrulama (Auth Service)

**Önemli:** Token almak için önce bu adımları yapmalısınız.

#### 1. Kullanıcı Kaydı (Register)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/auth/register`
*   **Body (JSON):**
    ```json
    {
      "username": "testuser",
      "password": "password123",
      "email": "test@ecochain.com",
      "role": "USER"
    }
    ```
*   **Beklenen Sonuç:** `200 OK` veya `201 Created`

#### 2. Kullanıcı Girişi (Login)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/auth/login`
*   **Body (JSON):**
    ```json
    {
      "username": "testuser",
      "password": "password123"
    }
    ```
*   **İşlem:** Dönen `accessToken` değerini kopyalayın ve Enviroment değişkenlerindeki `jwt_token` alanına yapıştırıp kaydedin.

#### 3. Token Yenileme (Refresh Token)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/auth/refresh`
*   **Body (JSON):**
    ```json
    {
      "refreshToken": "<Login yanıtından gelen refreshToken değerini buraya yapıştırın>"
    }
    ```

---

### Bölüm 2: Kullanıcı İşlemleri (User Service)

#### 4. Profil Görüntüleme
*   **Method:** `GET`
*   **URL:** `{{base_url}}/api/users/profile`
*   **Beklenen Sonuç:** Giriş yapan kullanıcının bilgileri.

#### 5. Profil Güncelleme
*   **Method:** `PUT`
*   **URL:** `{{base_url}}/api/users/profile`
*   **Body (JSON):**
    ```json
    {
      "email": "newemail@ecochain.com",
      "preferredDeafultUnit": "kg"
    }
    ```

---

### Bölüm 3: Emisyon Faktörleri (Emission Factor Service)

#### 6. Faktör Arama (Search)
*   **Method:** `GET`
*   **URL:** `{{base_url}}/api/factors?region=US&category=Transport`
*   **Not:** Parametreleri (Query Params) değiştirebilirsiniz.

#### 7. Yeni Faktör Ekleme (Create - Sadece Admin)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/factors`
*   **Body (JSON):**
    ```json
    {
      "factorName": "Custom Truck Factor",
      "categoryCode": "LOGISTICS",
      "dataSource": "CUSTOM",
      "factorValue": 0.5,
      "unitNumerator": "kg_co2e",
      "unitDenominator": "tkm",
      "region": "TR"
    }
    ```
*   **Not:** Bunu test etmek için `ADMIN` rolüyle kayıt olmuş bir kullanıcıyla giriş yapmanız gerekebilir.

#### 8. Faktör Detayı Getirme (Get by ID)
*   **Method:** `GET`
*   **URL:** `{{base_url}}/api/factors/{id}`
*   **Not:** `{id}` yerine 6. adımdaki arama sonucundan dönen bir ID yapıştırın.

---

### Bölüm 4: Hesaplama Servisi (Calculation Service)

#### 9. Lojistik Hesaplama
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/v1/calculate/logistics`
*   **Body (JSON):**
    ```json
    {
      "weight": 1000,
      "weightUnit": "kg",
      "distance": 500,
      "distanceUnit": "km",
      "transportMode": "road",
      "vehicleType": "heavy_truck"
    }
    ```

#### 10. Enerji Hesaplama
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/v1/calculate/energy`
*   **Body (JSON):**
    ```json
    {
      "consumption": 5000,
      "unit": "kWh",
      "region": "US",
      "energySource": "grid_mix"
    }
    ```

#### 11. Satın Alma Hesaplama (Procurement)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/v1/calculate/procurement`
*   **Body (JSON):**
    ```json
    {
        "materialWeight": 500,
        "materialType": "steel"
    }
    ```

#### 12. Harcama Bazlı Hesaplama (Spend)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/v1/calculate/spend`
*   **Body (JSON):**
    ```json
    {
      "amount": 10000,
      "currency": "USD",
      "merchantCategoryCode": "5045"
    }
    ```

#### 13. Toplu Hesaplama (Batch)
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/v1/calculate/batch`
*   **Body (JSON):**
    ```json
    [
      {
        "type": "logistics",
        "data": { "weight": 100, "distance": 200, "mode": "road" }
      },
      {
        "type": "energy",
        "data": { "consumption": 100, "region": "TR" }
      }
    ]
    ```

---

### Bölüm 5: Raporlama ve Proje (Reporting Service)

#### 14. Proje Oluşturma
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/projects`
*   **Body (JSON):**
    ```json
    {
      "name": "Q1 Logistics Report",
      "description": "First quarter emission analysis"
    }
    ```
*   **İşlem:** Dönen proje ID'sini not edin.

#### 15. Projeye Log Ekleme
*   **Method:** `POST`
*   **URL:** `{{base_url}}/api/projects/{projectId}/logs`
*   **Not:** `{projectId}` yerine yukarıdaki ID'yi yazın.
*   **Body (JSON):**
    ```json
    {
      "calculationId": "calc_12345",
      "co2Equivalent": 150.5,
      "activityType": "LOGISTICS"
    }
    ```

#### 16. Proje İstatistiklerini Getirme
*   **Method:** `GET`
*   **URL:** `{{base_url}}/api/projects/{projectId}/stats`

#### 17. Rapor Dışa Aktarma (Export)
*   **Method:** `GET`
*   **URL:** `{{base_url}}/api/reports/export?projectId={projectId}&format=csv`
*   **Beklenen Sonuç:** İndirilebilir bir CSV dosyası içeriği.
