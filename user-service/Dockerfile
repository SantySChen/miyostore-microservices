# Stage 1: Build
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder
WORKDIR /app

# Copy parent pom
COPY pom.xml .

# Copy common module
COPY common/pom.xml common/pom.xml
COPY common/src common/src

# Copy user-service
COPY user-service/pom.xml user-service/pom.xml
COPY user-service/src user-service/src

# Build
RUN mvn clean package -pl common,user-service -am -DskipTests

# Stage 2: Run
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/user-service/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]