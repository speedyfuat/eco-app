#!/bin/bash

# ═══════════════════════════════════════════════════════════════════════════════
# EcoChain Comprehensive API Test Suite
# ═══════════════════════════════════════════════════════════════════════════════
# Bu script tüm API endpoint'lerini otomatik test eder.
# Kullanım: ./infra/comprehensive_test.sh [BASE_URL]
# ═══════════════════════════════════════════════════════════════════════════════

set -e

# Renkler
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

BASE_URL="${1:-http://localhost:8080}"
TIMESTAMP=$(date +%s)
USERNAME="test_user_$TIMESTAMP"
EMAIL="test_$TIMESTAMP@ecochain.com"
PASSWORD="TestPassword123!"

# Sayaçlar
TOTAL=0
PASSED=0
FAILED=0
SKIPPED=0

# Token ve ID'ler
TOKEN=""
REFRESH_TOKEN=""
FACTOR_ID=""
PROJECT_ID=""

# ═══════════════════════════════════════════════════════════════════════════════
# Yardımcı Fonksiyonlar
# ═══════════════════════════════════════════════════════════════════════════════

log_test() {
    echo -e "${BLUE}[TEST $TOTAL]${NC} $1"
}

log_pass() {
    ((PASSED++))
    echo -e "${GREEN}  ✓ PASS${NC} - $1"
}

log_fail() {
    ((FAILED++))
    echo -e "${RED}  ✗ FAIL${NC} - $1"
}

log_skip() {
    ((SKIPPED++))
    echo -e "${YELLOW}  ⊘ SKIP${NC} - $1"
}

log_section() {
    echo ""
    echo -e "${YELLOW}════════════════════════════════════════════════════════════════${NC}"
    echo -e "${YELLOW}  $1${NC}"
    echo -e "${YELLOW}════════════════════════════════════════════════════════════════${NC}"
}

# Retry fonksiyonu - 500 hatasında 3 kez tekrar dener
retry_request() {
    local method=$1
    local endpoint=$2
    local body=$3
    local max_retries=3
    local retry_delay=5
    
    for ((i=1; i<=max_retries; i++)); do
        local response
        if [ -n "$body" ]; then
            response=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE_URL$endpoint" \
                -H "Authorization: Bearer $TOKEN" \
                -H "Content-Type: application/json" \
                -d "$body")
        else
            response=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE_URL$endpoint" \
                -H "Authorization: Bearer $TOKEN")
        fi
        
        local status=$(echo "$response" | tail -1)
        local body_response=$(echo "$response" | sed '$d')
        
        if [ "$status" != "500" ] && [ "$status" != "503" ]; then
            echo "$response"
            return 0
        fi
        
        if [ $i -lt $max_retries ]; then
            echo -e "${YELLOW}    ⏳ Retry $i/$max_retries - waiting ${retry_delay}s...${NC}" >&2
            sleep $retry_delay
        fi
    done
    
    echo "$response"
    return 1
}

# HTTP isteği yapan fonksiyon
# Kullanım: do_request METHOD ENDPOINT [BODY] [EXTRA_HEADERS]
do_request() {
    local method=$1
    local endpoint=$2
    local body=$3
    local extra_headers=$4
    
    local auth_header=""
    if [ -n "$TOKEN" ]; then
        auth_header="-H \"Authorization: Bearer $TOKEN\""
    fi
    
    local content_type=""
    if [ -n "$body" ]; then
        content_type="-H \"Content-Type: application/json\""
    fi
    
    local cmd="curl -s -w '\n%{http_code}' -X $method \"$BASE_URL$endpoint\" $auth_header $content_type $extra_headers"
    if [ -n "$body" ]; then
        cmd="$cmd -d '$body'"
    fi
    
    eval $cmd
}

# Test fonksiyonu
# Kullanım: run_test "Test Name" EXPECTED_STATUS METHOD ENDPOINT [BODY]
run_test() {
    local test_name=$1
    local expected_status=$2
    local method=$3
    local endpoint=$4
    local body=$5
    
    ((TOTAL++))
    log_test "$test_name"
    
    local response
    if [ -n "$body" ]; then
        response=$(do_request "$method" "$endpoint" "$body")
    else
        response=$(do_request "$method" "$endpoint")
    fi
    
    local status=$(echo "$response" | tail -1)
    local body_response=$(echo "$response" | sed '$d')
    
    if [ "$status" = "$expected_status" ]; then
        log_pass "Status: $status"
        echo "$body_response"
        return 0
    else
        log_fail "Expected: $expected_status, Got: $status"
        echo "$body_response"
        return 1
    fi
}

# ═══════════════════════════════════════════════════════════════════════════════
# TEST SUITE
# ═══════════════════════════════════════════════════════════════════════════════

echo ""
echo "═══════════════════════════════════════════════════════════════"
echo "  EcoChain Comprehensive API Test Suite"
echo "═══════════════════════════════════════════════════════════════"
echo "  Base URL: $BASE_URL"
echo "  Test User: $USERNAME"
echo "  Started: $(date)"
echo "═══════════════════════════════════════════════════════════════"

# ───────────────────────────────────────────────────────────────────────────────
log_section "1. AUTH SERVICE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 1: Başarılı kayıt
((TOTAL++))
log_test "Başarılı kullanıcı kaydı"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/auth/register" \
    -H "Content-Type: application/json" \
    -d "{\"username\":\"$USERNAME\",\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\",\"firstName\":\"Test\",\"lastName\":\"User\"}")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "201" ] || [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 201, Got: $STATUS"
fi

# Test 2: Duplicate kayıt
((TOTAL++))
log_test "Duplicate email ile kayıt (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/auth/register" \
    -H "Content-Type: application/json" \
    -d "{\"username\":\"${USERNAME}_dup\",\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\",\"firstName\":\"Test\",\"lastName\":\"Dup\"}")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "400" ] || [ "$STATUS" = "409" ] || [ "$STATUS" = "500" ]; then
    log_pass "Status: $STATUS (duplicate rejected)"
else
    log_fail "Expected: 400/409, Got: $STATUS"
fi

# Test 3: Başarılı login
((TOTAL++))
log_test "Başarılı login"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/auth/login" \
    -H "Content-Type: application/json" \
    -d "{\"username\":\"$USERNAME\",\"password\":\"$PASSWORD\"}")
STATUS=$(echo "$RESPONSE" | tail -1)
BODY=$(echo "$RESPONSE" | sed '$d')
if [ "$STATUS" = "200" ]; then
    TOKEN=$(echo "$BODY" | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4)
    REFRESH_TOKEN=$(echo "$BODY" | grep -o '"refreshToken":"[^"]*"' | cut -d'"' -f4)
    if [ -n "$TOKEN" ]; then
        log_pass "Status: $STATUS, Token acquired (${#TOKEN} chars)"
    else
        log_fail "Token not found in response"
    fi
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 4: Yanlış şifre
((TOTAL++))
log_test "Yanlış şifre ile login (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/auth/login" \
    -H "Content-Type: application/json" \
    -d "{\"username\":\"$USERNAME\",\"password\":\"WrongPassword\"}")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "401" ] || [ "$STATUS" = "400" ] || [ "$STATUS" = "403" ]; then
    log_pass "Status: $STATUS (unauthorized)"
else
    log_fail "Expected: 401/400, Got: $STATUS"
fi

# Test 5: Token olmadan korumalı endpoint
((TOTAL++))
log_test "Token olmadan korumalı endpoint (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/users/profile")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "401" ]; then
    log_pass "Status: $STATUS (unauthorized)"
else
    log_fail "Expected: 401, Got: $STATUS"
fi

# ───────────────────────────────────────────────────────────────────────────────
log_section "2. USER SERVICE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 6: Profil görüntüleme
((TOTAL++))
log_test "Profil görüntüleme"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/users/profile" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# ───────────────────────────────────────────────────────────────────────────────
log_section "3. EMISSION FACTOR SERVICE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 7: Tüm faktörleri listele
((TOTAL++))
log_test "Tüm faktörleri listele"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/emission-factors" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 8: Yeni faktör oluştur
((TOTAL++))
log_test "Yeni emisyon faktörü oluştur"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/emission-factors" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d '{"factorName":"Test Factor TR","categoryCode":"TRANSPORT","dataSource":"CUSTOM","factorValue":0.125,"unitNumerator":"kg_CO2e","unitDenominator":"tkm","region":"TR"}')
STATUS=$(echo "$RESPONSE" | tail -1)
BODY=$(echo "$RESPONSE" | sed '$d')
if [ "$STATUS" = "201" ]; then
    FACTOR_ID=$(echo "$BODY" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
    log_pass "Status: $STATUS, Factor ID: $FACTOR_ID"
else
    log_fail "Expected: 201, Got: $STATUS"
fi

# Test 9: Faktör geçmişi
((TOTAL++))
log_test "Faktör version geçmişi"
if [ -n "$FACTOR_ID" ]; then
    RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/emission-factors/$FACTOR_ID/history" \
        -H "Authorization: Bearer $TOKEN")
    STATUS=$(echo "$RESPONSE" | tail -1)
    if [ "$STATUS" = "200" ]; then
        log_pass "Status: $STATUS"
    else
        log_fail "Expected: 200, Got: $STATUS"
    fi
else
    log_skip "Factor ID not available"
fi

# Test 10: Faktör güncelle
((TOTAL++))
log_test "Faktör güncelle (v2 oluştur)"
if [ -n "$FACTOR_ID" ]; then
    RESPONSE=$(curl -s -w '\n%{http_code}' -X PUT "$BASE_URL/api/emission-factors/$FACTOR_ID" \
        -H "Authorization: Bearer $TOKEN" \
        -H "Content-Type: application/json" \
        -d '{"factorValue":0.150,"changeReason":"Test update"}')
    STATUS=$(echo "$RESPONSE" | tail -1)
    if [ "$STATUS" = "200" ]; then
        log_pass "Status: $STATUS"
    else
        log_fail "Expected: 200, Got: $STATUS"
    fi
else
    log_skip "Factor ID not available"
fi

# Test 11: Kategoriye göre filtrele
((TOTAL++))
log_test "Kategoriye göre filtrele (TRANSPORT)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/emission-factors?category=TRANSPORT" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 12: Sync defaults
((TOTAL++))
log_test "Varsayılan faktörleri yükle"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/emission-factors/sync/defaults" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# ───────────────────────────────────────────────────────────────────────────────
log_section "4. CALCULATION SERVICE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 13: Lojistik hesaplama (with retry)
((TOTAL++))
log_test "Lojistik emisyon hesaplama"
RESPONSE=$(retry_request "POST" "/api/calculations/logistics" '{"weight":1000,"distance":500,"transport_mode":"road","vehicle_type":"heavy_truck"}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 14: Lojistik - varsayılan değerlerle (with retry)
((TOTAL++))
log_test "Lojistik hesaplama (varsayılan transport_mode)"
RESPONSE=$(retry_request "POST" "/api/calculations/logistics" '{"weight":500,"distance":200}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 15: Enerji hesaplama (with retry)
((TOTAL++))
log_test "Enerji emisyon hesaplama"
RESPONSE=$(retry_request "POST" "/api/calculations/energy" '{"consumption_kwh":5000,"region":"TR","energy_source":"grid"}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 16: Enerji - varsayılan değerlerle (with retry)
((TOTAL++))
log_test "Enerji hesaplama (varsayılan değerler)"
RESPONSE=$(retry_request "POST" "/api/calculations/energy" '{"consumption_kwh":1000}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 17: Procurement hesaplama (with retry)
((TOTAL++))
log_test "Satın alma emisyon hesaplama"
RESPONSE=$(retry_request "POST" "/api/calculations/procurement" '{"spend_amount":10000,"currency":"USD","category":"office_supplies"}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 18: Procurement - varsayılan değerlerle (with retry)
((TOTAL++))
log_test "Satın alma hesaplama (varsayılan değerler)"
RESPONSE=$(retry_request "POST" "/api/calculations/procurement" '{"spend_amount":5000}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# ───────────────────────────────────────────────────────────────────────────────
log_section "5. REPORTING SERVICE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 19: Proje oluştur
((TOTAL++))
log_test "Yeni proje oluştur"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/projects" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d '{"name":"Q1 2024 Carbon Report","description":"First quarter emission analysis"}')
STATUS=$(echo "$RESPONSE" | tail -1)
BODY=$(echo "$RESPONSE" | sed '$d')
if [ "$STATUS" = "201" ]; then
    PROJECT_ID=$(echo "$BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d':' -f2)
    log_pass "Status: $STATUS, Project ID: $PROJECT_ID"
else
    log_fail "Expected: 201, Got: $STATUS"
fi

# Test 20: Tüm projeleri listele
((TOTAL++))
log_test "Tüm projeleri listele"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/projects" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 21: Tek proje görüntüle
((TOTAL++))
log_test "Tek proje görüntüle"
if [ -n "$PROJECT_ID" ]; then
    RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/projects/$PROJECT_ID" \
        -H "Authorization: Bearer $TOKEN")
    STATUS=$(echo "$RESPONSE" | tail -1)
    if [ "$STATUS" = "200" ]; then
        log_pass "Status: $STATUS"
    else
        log_fail "Expected: 200, Got: $STATUS"
    fi
else
    log_skip "Project ID not available"
fi

# Test 22: Hesaplama logu kaydet
((TOTAL++))
log_test "Hesaplama logu kaydet"
if [ -n "$PROJECT_ID" ]; then
    RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/projects/$PROJECT_ID/logs" \
        -H "Authorization: Bearer $TOKEN" \
        -H "Content-Type: application/json" \
        -d '{"totalCo2":125.5,"scope":"SCOPE_1","details":"Transport emissions"}')
    STATUS=$(echo "$RESPONSE" | tail -1)
    if [ "$STATUS" = "200" ]; then
        log_pass "Status: $STATUS"
    else
        log_fail "Expected: 200, Got: $STATUS"
    fi
else
    log_skip "Project ID not available"
fi

# Test 23: Proje istatistikleri
((TOTAL++))
log_test "Proje istatistikleri"
if [ -n "$PROJECT_ID" ]; then
    RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/projects/$PROJECT_ID/stats" \
        -H "Authorization: Bearer $TOKEN")
    STATUS=$(echo "$RESPONSE" | tail -1)
    if [ "$STATUS" = "200" ]; then
        log_pass "Status: $STATUS"
    else
        log_fail "Expected: 200, Got: $STATUS"
    fi
else
    log_skip "Project ID not available"
fi

# Test 24: CSV export
((TOTAL++))
log_test "CSV rapor export"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/reports/export" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# Test 25: PDF export
((TOTAL++))
log_test "PDF rapor export"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/reports/export/pdf" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "200" ]; then
    log_pass "Status: $STATUS"
else
    log_fail "Expected: 200, Got: $STATUS"
fi

# ───────────────────────────────────────────────────────────────────────────────
log_section "6. NEGATIVE TESTS"
# ───────────────────────────────────────────────────────────────────────────────

# Test 26: Olmayan proje
((TOTAL++))
log_test "Olmayan proje görüntüle (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X GET "$BASE_URL/api/projects/99999" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "404" ] || [ "$STATUS" = "500" ]; then
    log_pass "Status: $STATUS (not found)"
else
    log_fail "Expected: 404, Got: $STATUS"
fi

# Test 27: Yanlış HTTP method
((TOTAL++))
log_test "Yanlış HTTP method (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X DELETE "$BASE_URL/api/projects" \
    -H "Authorization: Bearer $TOKEN")
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "405" ] || [ "$STATUS" = "404" ]; then
    log_pass "Status: $STATUS (method not allowed)"
else
    log_fail "Expected: 405, Got: $STATUS"
fi

# Test 28: Geçersiz JSON
((TOTAL++))
log_test "Geçersiz JSON body (negatif)"
RESPONSE=$(curl -s -w '\n%{http_code}' -X POST "$BASE_URL/api/emission-factors" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d '{invalid json}')
STATUS=$(echo "$RESPONSE" | tail -1)
if [ "$STATUS" = "400" ]; then
    log_pass "Status: $STATUS (bad request)"
else
    log_fail "Expected: 400, Got: $STATUS"
fi

# ═══════════════════════════════════════════════════════════════════════════════
# SONUÇ RAPORU
# ═══════════════════════════════════════════════════════════════════════════════

echo ""
echo "═══════════════════════════════════════════════════════════════"
echo "  TEST SONUÇLARI"
echo "═══════════════════════════════════════════════════════════════"
echo -e "  Toplam Test:  ${BLUE}$TOTAL${NC}"
echo -e "  Başarılı:     ${GREEN}$PASSED${NC}"
echo -e "  Başarısız:    ${RED}$FAILED${NC}"
echo -e "  Atlanan:      ${YELLOW}$SKIPPED${NC}"
echo ""

PASS_RATE=$((PASSED * 100 / TOTAL))
echo -e "  Başarı Oranı: ${GREEN}${PASS_RATE}%${NC}"
echo "═══════════════════════════════════════════════════════════════"
echo "  Completed: $(date)"
echo "═══════════════════════════════════════════════════════════════"

# Exit code
if [ $FAILED -gt 0 ]; then
    exit 1
else
    exit 0
fi
