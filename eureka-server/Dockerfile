FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /workspace/target/eureka-server-*.jar app.jar
RUN useradd --system --uid 10001 spring
USER 10001

EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
