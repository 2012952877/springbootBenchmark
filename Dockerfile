# Dockerfile for Spring Boot applications
# This single Dockerfile can be used by both services in docker-compose.
FROM openjdk:17-slim

# Jar file argument, will be specified in docker-compose.yml
ARG JAR_FILE=*.jar

# Copy the jar file to the container
COPY ${JAR_FILE} app.jar

# Expose the application ports used by the services
EXPOSE 8080 8081

# Run the application
ENTRYPOINT ["java","-jar","/app.jar"]