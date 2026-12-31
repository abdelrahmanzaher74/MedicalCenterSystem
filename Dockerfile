# docker build -t medical-center . && docker run --rm -p 8080:8080 medical-center
# Without DATABASE_URL the site keeps a database in memory, with made-up data that resets when it stops.

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B -DskipTests package
# Java can prepare classes for a faster start only when they are in jar files
RUN cd target/medical-center && jar -cf /site.jar -C WEB-INF/classes . \
    && rm WEB-INF/classes/META-INF/persistence.xml \
    && printf '%s\n' '-cp' "/app/site.jar:$(ls WEB-INF/lib/*.jar | sed 's|^|/app/pages/|' | paste -sd:)" \
       '-Xmx200m' '-Xss512k' '-XX:MaxMetaspaceSize=128m' '-XX:ReservedCodeCacheSize=48m' '-XX:+UseSerialGC' '-XX:TieredStopAtLevel=1' > /java.args

FROM eclipse-temurin:25-jre
RUN useradd --system site && mkdir -p /app/ready && chown site /app/ready
COPY --from=build /site.jar /java.args /app/
COPY --from=build /src/target/medical-center /app/pages
WORKDIR /app/pages
USER site
# Runs the site once and saves its loaded classes. A free host stops the site when nobody uses it, and this makes every start faster
RUN java @/app/java.args -XX:AOTCacheOutput=/app/ready/site.aot com.medical.Main --practice && test -s /app/ready/site.aot
EXPOSE 8080
CMD ["java", "@/app/java.args", "-XX:AOTCache=/app/ready/site.aot", "com.medical.Main"]
