#!/usr/bin/env bash
# ──────────────────────────────────────────────────────────────────────────────
# How to add the authorization-server example to your repository
# Run these commands from the root of your cloned repo.
# ──────────────────────────────────────────────────────────────────────────────

set -euo pipefail

# 1. Make sure you're on master and up to date
git checkout master
git pull origin master

# 2. Create and switch to the feature branch
git checkout -b feature/authorization-server

# 3. Copy the new/modified files into place
#    (adjust the source path to wherever you extracted the zip / folder)
SRC="<path-to-extracted-files>/authorization-server-branch"

cp "$SRC/pom.xml" pom.xml

mkdir -p src/main/java/de/demo/authserver
cp "$SRC/src/main/java/de/demo/authserver/AuthorizationServerConfig.java" \
   src/main/java/de/demo/authserver/
cp "$SRC/src/main/java/de/demo/authserver/AppSecurityConfig.java" \
   src/main/java/de/demo/authserver/
cp "$SRC/src/main/java/de/demo/authserver/ResourceServerConfig.java" \
   src/main/java/de/demo/authserver/

mkdir -p src/main/java/de/demo/controller
cp "$SRC/src/main/java/de/demo/controller/AlbumApiController.java" \
   src/main/java/de/demo/controller/
cp "$SRC/src/main/java/de/demo/controller/HomeController.java" \
   src/main/java/de/demo/controller/

cp "$SRC/src/main/resources/application.properties" \
   src/main/resources/application.properties

mkdir -p src/main/resources/templates
cp "$SRC/src/main/resources/templates/home.mustache" \
   src/main/resources/templates/

mkdir -p src/test/java/de/demo
cp "$SRC/src/test/java/de/demo/AuthorizationServerIntegrationTest.java" \
   src/test/java/de/demo/

cp "$SRC/AUTHORIZATION_SERVER.md" AUTHORIZATION_SERVER.md

# 4. Build to verify everything compiles
./mvnw clean verify -q

# 5. Stage and commit
git add .
git commit -m "feat: add Spring Authorization Server example

- Embeds Spring Authorization Server on port 9000
- Two registered clients: albums-client (auth code + PKCE) and
  service-client (client_credentials)
- ResourceServerConfig protects /api/** with JWT Bearer tokens
- AlbumApiController exposes /api/albums (scope: albums.read)
- Integration tests for discovery, JWKs, 401 enforcement, and form login
- AUTHORIZATION_SERVER.md with setup and cURL / Postman walkthrough"

# 6. Push
git push -u origin feature/authorization-server

echo ""
echo "Done! Branch 'feature/authorization-server' is now on GitHub."
echo "Open a pull request at:"
echo "  https://github.com/lauraliparulo/spring-security-7-webmvc-demos/compare/feature/authorization-server"
