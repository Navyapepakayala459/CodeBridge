FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
# The base image already has curl, which the health check in docker-compose.yml uses.
RUN useradd --system --create-home codebridge
USER codebridge
WORKDIR /home/codebridge
COPY --from=build /app/target/codebridge.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
