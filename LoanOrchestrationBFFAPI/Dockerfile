# ─────────────────────────────────────────────────────────────────────────────
# Stage 1 — Build
#   Uses the full JDK so Gradle can compile and package the Spring Boot fat-jar.
#   Gradle wrapper downloads itself on first run; subsequent builds use the
#   Docker layer cache as long as build.gradle / settings.gradle are unchanged.
# ─────────────────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy wrapper scripts and config before source so dependency layers are cached
COPY gradle/          gradle/
COPY gradlew          gradlew
COPY build.gradle     build.gradle
COPY settings.gradle  settings.gradle

RUN chmod +x gradlew

# Pre-fetch Gradle distribution and all declared dependencies
RUN ./gradlew dependencies --no-daemon --quiet

# Copy source tree and build the executable fat-jar
COPY src/ src/

RUN ./gradlew bootJar --no-daemon --quiet


# ─────────────────────────────────────────────────────────────────────────────
# Stage 2 — Runtime
#   Lean JRE-only image; no build tooling included.
#   Runs as a non-root user for security hardening.
# ─────────────────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Create a dedicated non-root user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /app/build/libs/*.jar app.jar

# Fix ownership so the non-root user can read the jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

# JVM flags tuned for containerised workloads:
#   UseContainerSupport  — respect cgroup memory/CPU limits instead of host totals
#   MaxRAMPercentage=75  — leave 25% headroom for the OS and off-heap buffers
#   urandom              — faster secure random seeding in containers
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
