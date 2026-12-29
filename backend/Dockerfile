# =========================
# Stage 1: Build Application
# =========================
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /app

# Copy pom.xml first so dependency layer is cached independently of source changes
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src

# Skip tests at build time; tests run via CI or mvn test separately
RUN mvn clean package -DskipTests -B

# =========================
# Stage 2: Run Application
# =========================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# curl is needed for the Docker healthcheck
RUN apk add --no-cache curl

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 8080

# UseContainerSupport: respects cgroup memory limits
# MaxRAMPercentage: uses up to 75% of the container's RAM for heap
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Xms256m", \
  "-Xmx512m", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
