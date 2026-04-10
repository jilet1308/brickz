FROM maven:3.9.11-eclipse-temurin-21 AS builder
WORKDIR /workspace

# Work around intermittent JDK 21.0.9 javac SIGSEGV in containerized builds.
ENV MAVEN_OPTS="-XX:-TieredCompilation"

COPY pom.xml /workspace/pom.xml
COPY gateway/pom.xml /workspace/gateway/pom.xml
COPY gateway/src /workspace/gateway/src

RUN mvn -f /workspace/pom.xml -pl gateway -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=builder /workspace/gateway/target/gateway-1.0-SNAPSHOT.jar /app/gateway.jar

EXPOSE 9009
ENTRYPOINT ["java", "-jar", "/app/gateway.jar"]

