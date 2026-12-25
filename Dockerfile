# ---------- Etape 1 : build + tests unitaires ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# on copie d'abord le pom pour profiter du cache des dependances
COPY pom.xml checkstyle.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
# tests unitaires + jacoco ; les tests d'integration (Testcontainers) tournent dans la CI
RUN mvn -B package

# ---------- Etape 2 : image d'execution ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S medbook && adduser -S medbook -G medbook \
    && apk add --no-cache curl

COPY --from=build /app/target/medbook.jar app.jar
USER medbook

# version affichee par /actuator/info, permet de distinguer v1 et v2 pendant un rolling update
ARG APP_VERSION=1.0.0
ENV APP_VERSION=$APP_VERSION

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"

HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
  CMD curl -fs http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
