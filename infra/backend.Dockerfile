FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --system app && mkdir -p /data/uploads && chown app /data/uploads
ENV UPLOAD_DIR=/data/uploads
VOLUME /data/uploads
USER app
COPY --from=build /src/target/backend.jar /app/backend.jar
EXPOSE 8095
ENTRYPOINT ["java","-jar","/app/backend.jar"]
