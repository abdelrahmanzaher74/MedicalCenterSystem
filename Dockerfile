# Demo: docker build -t medical-center . && docker run --rm -p 8080:8080 medical-center
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package

FROM tomcat:10.1-jre17-temurin
# In-memory demo database. Set DB_URL, DB_USER and DB_PASSWORD to use SQL Server instead.
ENV DB_URL="jdbc:h2:mem:medical;DB_CLOSE_DELAY=-1"
COPY --from=build /src/target/MedicalCenterSystem-1.0.war webapps/ROOT.war
EXPOSE 8080
