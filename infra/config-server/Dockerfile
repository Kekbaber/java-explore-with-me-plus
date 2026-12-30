FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -pl infra/config-server -am -DskipTests
ENTRYPOINT ["java", "-jar", "/app/infra/config-server/target/config-server.jar"]
