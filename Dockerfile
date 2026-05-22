# Multi-stage Dockerfile for Backend service: build the JAR inside the image
# Use Maven image with Java 21
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /build
ARG MAVEN_PROFILE=local
# Copy only necessary files
COPY pom.xml pom.xml
COPY lombok.config lombok.config
COPY src src
RUN mvn -B -DskipTests package -P${MAVEN_PROFILE}

# Runtime stage - Java 21 JRE
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/*.jar /app/app.jar
ENV SPRING_PROFILES_ACTIVE=${SPRING_PROFILES_ACTIVE:-local}
EXPOSE 8080
ENTRYPOINT ["sh","-c","java -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE} -jar /app/app.jar"]
