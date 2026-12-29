# syntax=docker/dockerfile:1
FROM eclipse-temurin:27-jdk AS build
WORKDIR /workspace

COPY pom.xml mvnw ./
COPY .mvn/ .mvn/
COPY printerra-registration/ printerra-registration/
COPY printerra-authorization/ printerra-authorization/
COPY printerra-orders/ printerra-orders/
COPY printerra-notifications/ printerra-notifications/

RUN chmod +x mvnw && sed -i 's/\r$//' mvnw
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -DskipTests -pl :printerra-registration-microservice -am clean package

FROM eclipse-temurin:27-jre AS runtime
WORKDIR /app
RUN mkdir -p /app/storage/orders /app/access && chown -R 10001:10001 /app
COPY --from=build /workspace/printerra-registration/printerra-registration-microservice/target/printerra-registration-microservice-0.0.1-SNAPSHOT.jar /app/app.jar
USER 10001:10001
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
