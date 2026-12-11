# syntax=docker/dockerfile:1

# ---- build stage: compile and package the jar -------------------------------------------------
FROM eclipse-temurin:24-jdk AS build
WORKDIR /workspace

# Resolve dependencies first so this layer is cached until the pom changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q -DskipTests package

# ---- runtime stage: a JRE, a non-root user and nothing else -------------------------------------
FROM eclipse-temurin:24-jre
RUN useradd --system --no-create-home --shell /usr/sbin/nologin marginalia
WORKDIR /app
COPY --from=build /workspace/target/marginalia-backend-*.jar app.jar
USER marginalia

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
