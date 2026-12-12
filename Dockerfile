
# Use Java 21 runtime
FROM eclipse-temurin:21-jre

# Set working directory
WORKDIR /app

# Copy Spring Boot JAR
COPY target/TaskManager-0.0.1-SNAPSHOT.jar app.jar

# Application port
EXPOSE 8083

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
