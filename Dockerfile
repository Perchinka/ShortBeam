FROM gradle:8.10.2-jdk21-alpine AS build

WORKDIR /workspace

COPY gradle gradle
COPY gradle.properties settings.gradle.kts ./
COPY app/build.gradle.kts app/build.gradle.kts
RUN gradle help --no-daemon

COPY app app
RUN gradle --refresh-dependencies :app:installDist --no-daemon

FROM eclipse-temurin:21-jre-alpine

ENV PORT=8080
EXPOSE 8080

WORKDIR /opt/app

COPY --from=build /workspace/app/build/install/app /opt/app

CMD ["/opt/app/bin/app"]


