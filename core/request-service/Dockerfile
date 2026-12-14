FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/request-service-0.0.1-SNAPSHOT-exec.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
