FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /project
COPY pom.xml .
COPY automation-framework/pom.xml automation-framework/pom.xml
COPY accessguard-app accessguard-app
RUN mvn -B -ntp -pl accessguard-app package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /project/accessguard-app/target/accessguard-app-1.0.0.jar app.jar
USER 65532
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
