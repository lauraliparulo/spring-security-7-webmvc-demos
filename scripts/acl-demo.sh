#!/usr/bin/env bash

set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
ALICE_USER="${ALICE_USER:-alice}"
ALICE_PASS="${ALICE_PASS:-password}"
BOB_USER="${BOB_USER:-bob}"
BOB_PASS="${BOB_PASS:-password}"
CAROL_USER="${CAROL_USER:-carol}"
CAROL_PASS="${CAROL_PASS:-password}"

USE_COLOR=1
if [[ ! -t 1 ]] || [[ -n "${NO_COLOR:-}" ]]; then
  USE_COLOR=0
fi

if [[ "$USE_COLOR" -eq 1 ]]; then
  C_RESET='\033[0m'
  C_BOLD='\033[1m'
  C_BLUE='\033[34m'
  C_GREEN='\033[32m'
  C_YELLOW='\033[33m'
  C_RED='\033[31m'
  C_CYAN='\033[36m'
else
  C_RESET=''
  C_BOLD=''
  C_BLUE=''
  C_GREEN=''
  C_YELLOW=''
  C_RED=''
  C_CYAN=''
fi

FAILURES=0
API_BODY=""
API_STATUS=""

print_header() {
  printf "\n${C_BOLD}${C_BLUE}== %s ==${C_RESET}\n" "$1"
}

print_info() {
  printf "${C_CYAN}[INFO]${C_RESET} %s\n" "$1"
}

print_ok() {
  printf "${C_GREEN}[PASS]${C_RESET} %s\n" "$1"
}

print_warn() {
  printf "${C_YELLOW}[WARN]${C_RESET} %s\n" "$1"
}

print_fail() {
  printf "${C_RED}[FAIL]${C_RESET} %s\n" "$1"
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    print_fail "Missing required command: $1"
    exit 1
  fi
}

json_escape() {
  printf '%s' "$1" | sed 's/"/\\"/g'
}

extract_json_id() {
  local body="$1"
  if command -v jq >/dev/null 2>&1; then
    printf '%s' "$body" | jq -r '.id // empty'
    return
  fi
  printf '%s' "$body" | sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' | head -n 1
}

api_call() {
  local method="$1"
  local user="$2"
  local pass="$3"
  local endpoint="$4"
  local payload="${5-}"

  local url="${BASE_URL}${endpoint}"
  local response

  if [[ -n "$payload" ]]; then
    response=$(curl -sS -u "${user}:${pass}" -X "$method" "$url" \
      -H "Content-Type: application/json" \
      -d "$payload" \
      -w "\n%{http_code}")
  else
    response=$(curl -sS -u "${user}:${pass}" -X "$method" "$url" \
      -w "\n%{http_code}")
  fi

  API_STATUS="${response##*$'\n'}"
  API_BODY="${response%$'\n'*}"
}

assert_status() {
  local expected="$1"
  local step="$2"
  if [[ "$API_STATUS" == "$expected" ]]; then
    print_ok "${step} (HTTP ${API_STATUS})"
  else
    print_fail "${step} (expected HTTP ${expected}, got ${API_STATUS})"
    if [[ -n "$API_BODY" ]]; then
      print_warn "Response body: ${API_BODY}"
    fi
    FAILURES=$((FAILURES + 1))
  fi
}

announce_user_matrix() {
  print_info "Demo matrix for album ${1}:"
  printf "  - %s => READ\n" "$BOB_USER"
  printf "  - %s => WRITE\n" "$CAROL_USER"
}

main() {
  require_cmd curl

  print_header "Spring ACL Runtime Demo"
  print_info "Target API: ${BASE_URL}"
  print_info "Tip: export BASE_URL/ALICE_PASS/BOB_PASS/CAROL_PASS to override defaults"

  print_header "Step 1: Create album #1 as Alice"
  local payload1
  payload1='{"artist":"Def Leppard","title":"Pyromania","yearOfRelease":1983,"genre":"rock"}'
  api_call "POST" "$ALICE_USER" "$ALICE_PASS" "/api/albums" "$payload1"
  assert_status "200" "Create album #1"

  local album1_id
  album1_id=$(extract_json_id "$API_BODY")
  if [[ -z "$album1_id" ]]; then
    print_fail "Could not parse album id from create response"
    print_warn "Response body: ${API_BODY}"
    exit 1
  fi
  print_info "Album #1 id: ${album1_id}"

  print_header "Step 2: Grant Bob READ and Carol WRITE on album #1"
  api_call "POST" "$ALICE_USER" "$ALICE_PASS" "/api/albums/${album1_id}/share?user=${BOB_USER}&perm=READ"
  assert_status "204" "Grant ${BOB_USER} READ on album #1"

  api_call "POST" "$ALICE_USER" "$ALICE_PASS" "/api/albums/${album1_id}/share?user=${CAROL_USER}&perm=WRITE"
  assert_status "204" "Grant ${CAROL_USER} WRITE on album #1"

  announce_user_matrix "$album1_id"

  print_header "Step 3: Verify Bob and Carol behaviors on album #1"
  api_call "GET" "$BOB_USER" "$BOB_PASS" "/api/albums/${album1_id}"
  assert_status "200" "${BOB_USER} can READ album #1"

  local bob_update
  bob_update='{"artist":"Def Leppard","title":"High n Dry","yearOfRelease":1981,"genre":"rock"}'
  api_call "PUT" "$BOB_USER" "$BOB_PASS" "/api/albums/${album1_id}" "$bob_update"
  assert_status "403" "${BOB_USER} cannot WRITE album #1"

  local carol_update
  carol_update='{"artist":"Def Leppard","title":"Hysteria","yearOfRelease":1987,"genre":"rock"}'
  api_call "PUT" "$CAROL_USER" "$CAROL_PASS" "/api/albums/${album1_id}" "$carol_update"
  assert_status "200" "${CAROL_USER} can WRITE album #1"

  print_header "Step 4: Prove object-specific ACL with album #2"
  local payload2
  payload2='{"artist":"Poison","title":"Flesh and Blood","yearOfRelease":1991,"genre":"rock"}'
  api_call "POST" "$ALICE_USER" "$ALICE_PASS" "/api/albums" "$payload2"
  assert_status "200" "Create album #2"

  local album2_id
  album2_id=$(extract_json_id "$API_BODY")
  if [[ -z "$album2_id" ]]; then
    print_fail "Could not parse second album id from create response"
    print_warn "Response body: ${API_BODY}"
    exit 1
  fi
  print_info "Album #2 id: ${album2_id}"

  api_call "POST" "$ALICE_USER" "$ALICE_PASS" "/api/albums/${album2_id}/share?user=${BOB_USER}&perm=WRITE"
  assert_status "204" "Grant ${BOB_USER} WRITE on album #2"

  local bob_update2
  bob_update2='{"artist":"Poison","title":"Native Tongue","yearOfRelease":1993,"genre":"rock"}'
  api_call "PUT" "$BOB_USER" "$BOB_PASS" "/api/albums/${album2_id}" "$bob_update2"
  assert_status "200" "${BOB_USER} can WRITE album #2"

  print_header "Summary"
  if [[ "$FAILURES" -eq 0 ]]; then
    print_ok "Demo succeeded. ACL behavior is visible per object, principal, and permission."
    print_info "Album #1: Bob=READ, Carol=WRITE"
    print_info "Album #2: Bob=WRITE"
    exit 0
  fi

  print_fail "Demo completed with ${FAILURES} failed checks"
  exit 1
}

main "$@"
