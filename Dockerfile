# syntax=docker/dockerfile:1

FROM node:24-alpine AS interfaz
WORKDIR /web
COPY web/package.json web/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --ignore-scripts --no-audit --no-fund
COPY web ./
RUN npm run build

FROM eclipse-temurin:25-jdk AS servidor
WORKDIR /huella
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp dependency:go-offline
COPY scripts/nif-permitidos.txt scripts/
COPY m0/aeat/esquemas m0/aeat/esquemas
COPY src/main src/main
COPY --from=interfaz /web/dist/web/browser src/main/resources/static
# Los tests ya han pasado en la CI, y aquí no hay Docker para levantar PostgreSQL.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package -Dmaven.test.skip=true \
 && java -Djarmode=tools -jar target/huella-*.jar extract --layers --launcher --destination capas

FROM eclipse-temurin:25-jre-alpine
RUN adduser -D -H huella
WORKDIR /huella
COPY --from=servidor /huella/capas/dependencies/ ./
COPY --from=servidor /huella/capas/spring-boot-loader/ ./
COPY --from=servidor /huella/capas/snapshot-dependencies/ ./
COPY --from=servidor /huella/capas/application/ ./
USER huella
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=5 \
  CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
