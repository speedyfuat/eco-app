#!/bin/bash

# Configuration
BASE_URL="http://localhost:8080"
USERNAME="test_api_user_$(date +%s)"
EMAIL="test_api_$(date +%s)@ecochain.com"
PASSWORD="Password123!"

echo "=================================================="
echo "Starting End-to-End API Test for EcoChain"
echo "=================================================="
echo "Target: $BASE_URL"
echo "User: $USERNAME"
echo "=================================================="

# Function to check HTTP status
check_status() {
  if [ "$1" -ge 200 ] && [ "$1" -lt 300 ]; then
    echo "✅ Success (Status: $1)"
  else
    echo "❌ Failed (Status: $1)"
    echo "Response: $2"
    # Don't exit on failure to allow testing other endpoints
  fi
}

# 1. Register
echo ""
echo "[1] Registering new user..."
REGISTER_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{
    \"username\": \"$USERNAME\",
    \"email\": \"$EMAIL\",
    \"password\": \"$PASSWORD\",
    \"firstName\": \"Test\",
    \"lastName\": \"User\"
  }")

HTTP_CODE=$(echo "$REGISTER_RESPONSE" | tail -n1)
BODY=$(echo "$REGISTER_RESPONSE" | sed '$d')
check_status "$HTTP_CODE" "$BODY"

# 2. Login
echo ""
echo "[2] Logging in..."
LOGIN_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{
    \"username\": \"$USERNAME\",
    \"password\": \"$PASSWORD\"
  }")

HTTP_CODE=$(echo "$LOGIN_RESPONSE" | tail -n1)
BODY=$(echo "$LOGIN_RESPONSE" | sed '$d')

if [ "$HTTP_CODE" -eq 200 ]; then
  echo "✅ Login Successful"
  # Extract Token (Simple grep/sed to avoid jq dependency if missing, though jq is better)
  TOKEN=$(echo "$BODY" |  grep -o '"accessToken":"[^"]*' | cut -d'"' -f4)
  
  if [ -z "$TOKEN" ]; then
    echo "❌ Error: Token is empty! Parsing failed."
    echo "Body: $BODY"
    exit 1
  fi
  
  echo "Token acquired (Length: ${#TOKEN})."
  
  # Decode JWT Payload (Middle part) to check Issuer
  PAYLOAD=$(echo "$TOKEN" | cut -d. -f2)
  # Fix padding
  REM=$((${#PAYLOAD} % 4))
  if [ $REM -eq 2 ]; then PAYLOAD="${PAYLOAD}=="; fi
  if [ $REM -eq 3 ]; then PAYLOAD="${PAYLOAD}="; fi
  
  DECODED_PAYLOAD=$(echo "$PAYLOAD" | base64 -d 2>/dev/null)
  echo "Decoded Token Payload: $DECODED_PAYLOAD"
else
  echo "❌ Login Failed"
  echo "Response: $BODY"
  exit 1
fi

# 3. Get Profile
echo ""
echo "[3] Fetching User Profile (User Service)..."
PROFILE_RESPONSE=$(curl -s -w "\n%{http_code}" -X GET "$BASE_URL/api/users/profile" \
  -H "Authorization: Bearer $TOKEN")

HTTP_CODE=$(echo "$PROFILE_RESPONSE" | tail -n1)
BODY=$(echo "$PROFILE_RESPONSE" | sed '$d')
check_status "$HTTP_CODE" "$BODY"

# 4. Create Emission Factor
echo ""
echo "[4] Creating Emission Factor (Emission Factor Service)..."
FACTOR_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/emission-factors" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"factorName\": \"Test Diesel Truck\",
    \"categoryCode\": \"transport\",
    \"dataSource\": \"CUSTOM\",
    \"factorValue\": 2.54,
    \"unitNumerator\": \"kgCO2e\",
    \"unitDenominator\": \"km\",
    \"region\": \"EU\",
    \"validFrom\": \"2024-01-01\"
  }")

HTTP_CODE=$(echo "$FACTOR_RESPONSE" | tail -n1)
BODY=$(echo "$FACTOR_RESPONSE" | sed '$d')
check_status "$HTTP_CODE" "$BODY"

# 5. Calculate Emissions
echo ""
echo "[5] Calculating Logistics Emissions (Calculation Service)..."
CALC_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/calculations/logistics" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"weight\": 1000,
    \"distance\": 500,
    \"transport_mode\": \"road\",
    \"vehicle_type\": \"truck\"
  }")

HTTP_CODE=$(echo "$CALC_RESPONSE" | tail -n1)
BODY=$(echo "$CALC_RESPONSE" | sed '$d')
check_status "$HTTP_CODE" "$BODY"

# 6. Create Project (Reporting Service)
echo ""
echo "[6] Creating Project (Reporting Service)..."
# Note: Trying likely path /api/reports/api/projects based on Gateway StripPrefix=2 acting on /api/reports/**
PROJECT_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL/api/reports/api/projects" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"name\": \"Test Impact Project\",
    \"description\": \"Automated test project\"
  }")

HTTP_CODE=$(echo "$PROJECT_RESPONSE" | tail -n1)
BODY=$(echo "$PROJECT_RESPONSE" | sed '$d')
check_status "$HTTP_CODE" "$BODY"

echo ""
echo "=================================================="
echo "Test Complete"
echo "=================================================="
