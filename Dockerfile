# Stage 1: Build with Maven & Java 21
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Lightweight Java 21 Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/careerconnect-1.0.0.jar app.jar
RUN mkdir -p /app/uploads/resumes /app/data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
