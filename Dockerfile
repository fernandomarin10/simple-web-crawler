FROM eclipse-temurin:25-jdk AS build

RUN apt-get update && \
    apt-get install -y maven && \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY . .

RUN mvn clean package \
    -Dmaven.plugins.shade.resource.ManifestResourceTransformer.mainClass="org.webcrawler.App"

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/webcrawler-1.0-SNAPSHOT.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]