# Stage 1: Build the SmartCart Java Maven automation project
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# Copy Maven descriptor and cache dependencies first
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy Java source code and compile + collect runtime dependencies
COPY src ./src
RUN mvn -B -DskipTests compile dependency:copy-dependencies -DoutputDirectory=target/dependency

# Stage 2: Lightweight Java 17 runtime image for interactive CLI execution
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY --from=builder /app/target/classes /app/classes
COPY --from=builder /app/target/dependency /app/libs

ENTRYPOINT ["java", "-Dfile.encoding=UTF-8", "-cp", "/app/classes:/app/libs/*", "com.smartcart.Main"]
