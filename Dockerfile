FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app

# Instala bash (caso o mvnw use /bin/bash) e certificados
RUN apk add --no-cache bash ca-certificates && update-ca-certificates

# Copia apenas o necessário para aproveitar cache
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Remove CRLF (Windows) e garante permissão de execução
RUN sed -i 's/\r$//' mvnw .mvn/wrapper/maven-wrapper.properties || true \
 && chmod +x mvnw

# Baixa dependências e compila
RUN ./mvnw dependency:go-offline -B
COPY src/ src/
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

COPY --from=builder /app/target/*.jar app.jar

RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
