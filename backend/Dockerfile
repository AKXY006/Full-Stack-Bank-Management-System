# ============================================
# Stage 1: Build the application with Maven
# ============================================
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# Copy Maven wrapper and pom.xml first (for layer caching)
COPY mvnw mvnw.cmd pom.xml ./
COPY .mvn .mvn

# Copy source code and build
COPY src src
RUN chmod +x mvnw && ./mvnw clean package -DskipTests -B

# ============================================
# Stage 2: Run the application
# ============================================
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/Bank-Management-System-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
