FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn --batch-mode clean verify

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/devops-planos-api-1.0.0.jar /app/app.jar
EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
