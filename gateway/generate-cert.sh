#!/usr/bin/env zsh
set -euo pipefail

# Generates a local self-signed certificate as a PKCS12 keystore for Spring Boot TLS.
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
CERT_DIR="$SCRIPT_DIR/src/main/resources/certs"
KEYSTORE_PATH="$CERT_DIR/local-dev.p12"
CERT_PATH="$CERT_DIR/local-dev.crt"

ALIAS="${TLS_CERT_ALIAS:-local-dev}"
STORE_PASSWORD="${TLS_KEYSTORE_PASSWORD:-changeit}"
VALIDITY_DAYS="${TLS_VALIDITY_DAYS:-825}"
DNAME="${TLS_DNAME:-CN=localhost, OU=Brickz, O=Brickz, L=Local, ST=Local, C=US}"
SAN="${TLS_SAN:-dns:localhost,ip:127.0.0.1,ip:::1}"

mkdir -p "$CERT_DIR"

if [[ -f "$KEYSTORE_PATH" ]]; then
  rm -f "$KEYSTORE_PATH"
fi

if [[ -f "$CERT_PATH" ]]; then
  rm -f "$CERT_PATH"
fi

keytool -genkeypair \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -sigalg SHA256withRSA \
  -validity "$VALIDITY_DAYS" \
  -storetype PKCS12 \
  -keystore "$KEYSTORE_PATH" \
  -storepass "$STORE_PASSWORD" \
  -keypass "$STORE_PASSWORD" \
  -dname "$DNAME" \
  -ext "SAN=${SAN}"

keytool -exportcert \
  -rfc \
  -alias "$ALIAS" \
  -keystore "$KEYSTORE_PATH" \
  -storepass "$STORE_PASSWORD" \
  -file "$CERT_PATH"

echo "Generated: $KEYSTORE_PATH"
echo "Exported cert: $CERT_PATH"
echo "Run with TLS enabled, for example:"
echo "  SERVER_SSL_ENABLED=true mvn spring-boot:run"


