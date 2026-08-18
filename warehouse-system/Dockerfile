# Build stage: needs Maven, the runtime image does not.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Dependencies are resolved from the pom alone, so this layer is cached and only
# re-runs when the pom changes - not on every source edit.
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Runtime stage: JRE only, no build toolchain, no source.
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# The application writes the H2 database to ./data and log4j2 writes to ./logs,
# both relative to the working directory. Created up front so they are owned by
# the unprivileged user rather than by root at first write.
RUN addgroup -S warehouse && adduser -S warehouse -G warehouse \
    && mkdir -p /app/data /app/logs \
    && chown -R warehouse:warehouse /app

COPY --from=build --chown=warehouse:warehouse /build/target/warehouse-system.jar app.jar

USER warehouse
EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
