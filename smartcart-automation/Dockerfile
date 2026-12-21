# Stage 1: Build the SmartCart Java Maven automation project
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests compile dependency:copy-dependencies -DoutputDirectory=target/dependency

# Stage 2: Java 17 runtime
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY --from=builder /app/target/classes /app/classes
COPY --from=builder /app/target/dependency /app/libs

RUN mkdir -p /app/reports

ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-cp", "/app/classes:/app/libs/*", "com.smartcart.Main"]
