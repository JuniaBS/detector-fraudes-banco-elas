# Imagem do backend (Spring Boot) para o deploy.
# Construir:  docker build -t banco-elas-api backend
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/banco-elas-*.jar app.jar
ENV TZ=America/Sao_Paulo
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
