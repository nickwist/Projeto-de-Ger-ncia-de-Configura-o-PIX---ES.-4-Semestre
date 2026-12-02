# 1º Etapa: Compilar
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .

RUN mvn dependency:copy-dependencies -DoutputDirectory=lib -DincludeScope=runtime

COPY src ./src

RUN mkdir -p out && find src -name "*.java" -print0 | xargs -0 javac -cp "lib/*" -d out


#2º Etapa: Executar
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/out ./out
COPY --from=build /app/lib ./lib

USER 10001

EXPOSE 7070
EXPOSE 9400

ENV PORT=7070

CMD ["java", "-cp", "out:lib/*", "api.ApiServer"]

