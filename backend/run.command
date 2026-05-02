#!/bin/bash
# ============================================
#  Backend - Spring Boot (Maven Wrapper)


cd "$(dirname "$0")" || exit 1
chmod +x mvnw 2>/dev/null
echo "Loading..."
./mvnw spring-boot:run
read -p "Press Enter to exit..."
