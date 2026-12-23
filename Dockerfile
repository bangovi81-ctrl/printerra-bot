# Этап сборки
FROM eclipse-temurin:27-jdk AS build

WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY src src

RUN ./mvnw -B clean package -DskipTests


# Этап запуска
FROM eclipse-temurin:27-jre

WORKDIR /app

RUN mkdir -p /app/storage \
    && chown -R 10001:10001 /app

COPY --from=build \
    /build/target/printerra-0.0.1-SNAPSHOT.jar \
    /app/app.jar

USER 10001:10001

ENTRYPOINT ["java", "-jar", "app.jar"]