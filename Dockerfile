# Public demo with example data in memory. See src/main/resources/application-demo.properties.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER 1000
CMD ["java", "-XX:TieredStopAtLevel=1", "-Dspring.profiles.active=demo", "-jar", "app.jar"]
