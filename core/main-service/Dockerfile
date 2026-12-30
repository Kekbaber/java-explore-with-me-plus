FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -pl core/main-service -am -DskipTests
ENTRYPOINT ["java", "-jar", "/app/core/main-service/target/main-service.jar"]
