
# Build stage
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY sb-ecom/ .
RUN mvn clean package -DskipTests

# Run stage
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
COPY sb-ecom/images/ ./images/
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
