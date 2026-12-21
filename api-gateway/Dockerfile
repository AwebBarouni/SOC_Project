# Etape 1 : compiler le service avec Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -q package -DskipTests

# Etape 2 : image legere qui contient seulement Java + le jar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8888
ENTRYPOINT ["java", "-Duser.timezone=Africa/Tunis", "-jar", "app.jar"]
