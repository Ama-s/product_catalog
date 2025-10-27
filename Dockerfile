FROM ubuntu:latest
LABEL authors="arkud"

FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

COPY pom.xml .

COPY mvnw .
COPY .mvn .mvn/

COPY src ./src

RUN ./mvnw package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre-alpine

ENV PORT 8080

EXPOSE ${PORT}

ARG JAR_FILE=target/*.jar
COPY --from=build /app/${JAR_FILE} app.jar

ENTRYPOINT ["java", "-jar", "/app.jar"]