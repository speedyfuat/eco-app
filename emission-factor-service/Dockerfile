# Build Stage
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY discovery-service/pom.xml discovery-service/pom.xml
COPY config-server/pom.xml config-server/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY user-service/pom.xml user-service/pom.xml
COPY calculation-service/pom.xml calculation-service/pom.xml
COPY emission-factor-service/pom.xml emission-factor-service/pom.xml
COPY reporting-service/pom.xml reporting-service/pom.xml

COPY emission-factor-service/src emission-factor-service/src
RUN mvn clean package -pl emission-factor-service -am -DskipTests

# Run Stage
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/emission-factor-service/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
