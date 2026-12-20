# Build the application. Tests are skipped because they need Docker themselves; run them with ./mvnw verify.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build

# Download dependencies in their own layer, so code changes do not download them again
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp dependency:go-offline

COPY src src
RUN ./mvnw -B -ntp package -DskipTests \
    && mv target/devices-api-*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Run it with only a Java runtime, as a user without root rights
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN adduser -S -H app

# Least to most frequently changed, so most rebuilds only replace the last layer
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

USER app
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=3 \
    CMD wget -q -O /dev/null http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "application.jar"]
