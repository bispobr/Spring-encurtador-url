# Runtime Java 21 (JRE), sem ferramentas de compilação desnecessárias.
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Executa a aplicação com UID/GID não privilegiados.
COPY --chown=10001:10001 target/url-0.0.1-SNAPSHOT.jar /app/url.jar
USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/url.jar"]
