# One image: Spring Boot serves both the API and the built React page.
FROM node:24-slim AS page
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS service
WORKDIR /build
COPY backend ./
COPY --from=page /build/dist ./src/main/resources/static
# Tests run in CI, where the Postgres container is available.
RUN sh ./mvnw -q -B package -DskipTests && cp target/therapist-matching-*.jar app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system app
USER app
COPY --from=service /build/app.jar /app.jar
# Sized for a 512 MB instance.
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:MaxRAMPercentage=45 -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
