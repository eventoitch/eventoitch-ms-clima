# Imagen de ejecucion de ms-clima
FROM docker.io/library/eclipse-temurin:17-jre

RUN useradd --system --uid 1001 app
WORKDIR /app
COPY target/ms-clima-*.jar app.jar
USER app

EXPOSE 8084
ENTRYPOINT ["java", "-Xmx256m", "-XX:+UseSerialGC", "-jar", "app.jar"]
