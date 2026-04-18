# ── school-service — SMS-ERP ──────────────────────────────────────────────
# Build: docker build -f school-service/Dockerfile -t sms-school-service .
# Or run all via: docker-compose up --build
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

# Copy parent pom + common first (for layer caching)
COPY pom.xml ./
COPY common ./common
COPY school-service ./school-service

# Build only this service (Maven install common first)
RUN mvn -pl common -am install -DskipTests -q && \
    mvn -pl school-service package -DskipTests -q

# ── Runtime image ──────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Add non-root user
RUN addgroup -S sms && adduser -S sms -G sms
USER sms

COPY --from=builder /build/school-service/target/*.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", \
  "-Xms256m", "-Xmx512m", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
