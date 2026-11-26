# syntax=docker/dockerfile:1

# ---------- build ----------
# Maven + JDK 27. The wrapper jar is gitignored, so the image uses the Maven on PATH instead of mvnw.
FROM maven:3.10-eclipse-temurin-27 AS build
WORKDIR /workspace

# Dependencies first: this layer only busts when pom.xml changes.
COPY pom.xml ./
RUN mvn -B -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# ---------- runtime ----------
FROM eclipse-temurin:27-jre

RUN groupadd --system app \
    && useradd --system --gid app --home-dir /app app

WORKDIR /app
# The boot repackage produces exactly one .jar; the leftover .jar.original does not match this glob.
COPY --from=build /workspace/target/*.jar app.jar

USER app
EXPOSE 8080

# Render/Fly inject PORT; application.yml reads it. MaxRAMPercentage keeps the heap inside the
# container limit instead of the JVM guessing the host's RAM.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
