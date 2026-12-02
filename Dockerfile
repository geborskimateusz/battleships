# Build and test with the JDK, run with the JRE. Usage: see README.md.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
# Gradle wrapper and dependencies first, so they are cached between source changes.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN ./gradlew --no-daemon --quiet dependencies > /dev/null
COPY src src
# `build` runs all tests: the image is only produced if they pass.
RUN ./gradlew --no-daemon build installDist

FROM eclipse-temurin:25-jre
COPY --from=build /app/build/install/battleships /app
COPY docker/entrypoint.sh /usr/local/bin/battleships
RUN chmod 755 /usr/local/bin/battleships
# Logs are written to the working directory; mount a host folder here.
WORKDIR /out
ENTRYPOINT ["battleships"]
CMD ["game"]
