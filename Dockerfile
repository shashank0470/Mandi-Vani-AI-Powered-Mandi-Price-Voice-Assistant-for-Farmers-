# Mandi Vani — Multi-stage Docker build
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw mvnw.cmd ./
RUN chmod +x mvnw
# Download dependencies
RUN ./mvnw dependency:go-offline -q
COPY src ./src
RUN ./mvnw clean package -DskipTests -q

FROM eclipse-temurin:21-jre
WORKDIR /app
# Create non-root user
RUN groupadd -r mandi && useradd -r -g mandi mandi
COPY --from=builder /build/target/*.jar app.jar
RUN chown -R mandi:mandi /app
USER mandi

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:5000/api/mandis || exit 1

EXPOSE 5000

# Environment variables must be injected at runtime:
#   DATA_GOV_API_KEY=your_key
#   MANDI_USE_SAVED_DATA=false   (to use live API)
#   MANDI_AI_PROVIDER=openai     (optional, for AI features)
#   MANDI_AI_API_KEY=your_ai_key
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
