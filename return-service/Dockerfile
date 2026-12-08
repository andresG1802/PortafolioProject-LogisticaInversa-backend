# Build context = raiz del backend (ver docker-compose.yml): el modulo hereda del pom.xml padre.
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
RUN apk add --no-cache maven
COPY pom.xml ./pom.xml
COPY return-service/pom.xml ./return-service/pom.xml
COPY return-service/src ./return-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -f return-service/pom.xml package -DskipTests --no-transfer-progress

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/return-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
