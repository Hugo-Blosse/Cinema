# ─── Etap 1: Build frontendu ───────────────────────────────────────
FROM node:22-alpine AS frontend-build
WORKDIR /app/frontend
COPY src/main/frontend/package*.json ./
RUN npm ci
COPY src/main/frontend/ ./
RUN npm run build && echo "=== Zawartość /app ===" && find /app -type f | head -30

# ─── Etap 2: Build backendu ────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS backend-build
WORKDIR /app
RUN apk add --no-cache maven
COPY pom.xml ./
COPY src/ ./src/
COPY --from=frontend-build /app/frontend/dist ./src/main/resources/static
RUN mvn -B clean package -DskipTests

# ─── Etap 3: Runtime ───────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=backend-build /app/target/Kino-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]