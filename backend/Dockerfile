# syntax=docker/dockerfile:1

# ---- build: compile the jar and split it into layers ----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src

# dependencies change less often than code, so they get their own cached layer
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests \
 && java -Djarmode=tools -jar target/lyricsync-backend-*.jar extract --layers --launcher --destination /extracted

# ---- runtime: JRE only, non-root ----
FROM eclipse-temurin:21-jre-alpine AS runtime
# repaired system packages that are newer than the base image; CI never takes this step from its cache
RUN apk upgrade --no-cache
# /data/audio is where the local storage adapter keeps uploads; a named volume mounted
# there inherits this ownership, so the non-root user can write to it
RUN addgroup -S app && adduser -S app -G app \
 && mkdir -p /data/audio && chown -R app:app /data
USER app
WORKDIR /app

COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
