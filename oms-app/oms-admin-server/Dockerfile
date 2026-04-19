FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/oms-admin-server-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 9091
ENTRYPOINT ["java","-jar","/app/app.jar"]
