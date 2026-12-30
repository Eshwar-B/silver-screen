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

# Unpacked, the app starts with about a third less work than from one large file
RUN cp target/*.jar app.jar && java -Djarmode=tools -jar app.jar extract --destination unpacked

# =========================
# Stage 2: Run Application
# =========================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# curl is needed for the Docker healthcheck
RUN apk add --no-cache curl

COPY --from=builder /app/unpacked/lib lib
COPY --from=builder /app/unpacked/app.jar app.jar

# Not root: a break-in stays inside this folder. The app writes its log file to logs, so that folder is its own.
RUN addgroup -S app && adduser -S app -G app && mkdir logs && chown app:app logs
USER app

EXPOSE 8080

# Sized for a server with 512 MB: Java needs about 150 MB on top of -Xmx.
# On a larger server, set JAVA_TOOL_OPTIONS there to replace these values.
ENV JAVA_TOOL_OPTIONS="-Xmx208m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Duser.timezone=Asia/Kolkata"

ENTRYPOINT ["java", "-jar", "app.jar"]
