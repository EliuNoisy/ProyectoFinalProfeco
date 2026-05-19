FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN mkdir -p /app/evidencias
COPY --from=build /app/target/quarkus-app/ ./quarkus-app/
EXPOSE 8083
CMD ["java", "-jar", "./quarkus-app/quarkus-run.jar"]
