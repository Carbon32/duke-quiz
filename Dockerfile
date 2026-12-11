FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN mkdir -p /app && chown 10001:10001 /app
COPY --from=build --chown=10001:10001 /workspace/target/quiz-0.0.1-SNAPSHOT.jar /app/quiz.jar
COPY --chown=10001:10001 questions /app/questions
COPY --chown=10001:10001 seed.sh /app/seed.sh
USER 10001:10001
EXPOSE 8081
ENTRYPOINT ["/bin/sh", "/app/seed.sh"]
