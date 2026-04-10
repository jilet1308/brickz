FROM maven:3.9.11-eclipse-temurin-21 AS builder
WORKDIR /workspace

COPY pom.xml /workspace/pom.xml
COPY config/pom.xml /workspace/config/pom.xml
COPY config/src /workspace/config/src

RUN mvn -f /workspace/pom.xml -pl config -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=builder /workspace/config/target/config-1.0-SNAPSHOT.jar /app/config.jar

EXPOSE 9011
ENTRYPOINT ["java", "-jar", "/app/config.jar"]

