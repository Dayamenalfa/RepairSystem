# Imagen de la API para producción (Render u otro servicio con Docker).
# Construir (desde la carpeta del proyecto):  docker build -t repairsystem-api apps/api

# Etapa 1: compilar con el Maven Wrapper del proyecto
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# Si el archivo mvnw quedó con saltos de línea de Windows (CRLF), Linux no puede ejecutarlo
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src src
RUN ./mvnw -B -q -DskipTests package

# Etapa 2: solo lo necesario para ejecutar
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --create-home app
COPY --from=build /app/target/*.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
# Memoria limitada (los servicios gratuitos dan unos 512 MB): recolector sencillo y compilación rápida
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
