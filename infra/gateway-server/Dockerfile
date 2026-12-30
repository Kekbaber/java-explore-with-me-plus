FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -pl infra/gateway-server -am -DskipTests
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/infra/gateway-server/target/gateway-server.jar"]
