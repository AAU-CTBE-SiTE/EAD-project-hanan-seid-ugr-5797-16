# build context is the repository root
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
RUN mvn -B -q -pl auth-user-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /src/auth-user-service/target/app.jar app.jar
USER app
ENTRYPOINT ["java","-jar","app.jar"]
