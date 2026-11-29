# Stage 1: Compile TypeScript frontend into target/classes/public/building.js
FROM node:22-alpine AS web-build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY tsconfig.json ./
COPY web ./web
RUN npm run build

# Stage 2: Build, test, and shade the Java artifact
FROM maven:3.9-eclipse-temurin-21-alpine AS java-build
WORKDIR /app
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
COPY --from=web-build /app/target/classes/public/building.js ./target/classes/public/building.js
RUN mvn -B package -Dexec.skip=true

# Stage 3: Minimal JRE runtime image
FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=java-build /app/target/elevator-sim-1.0.jar /app/app.jar

ENV PORT=7070
EXPOSE 7070

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-cp", "/app/app.jar", "com.github.phidescode.elevatorsimapi.ElevatorWeb"]