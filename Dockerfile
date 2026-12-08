FROM eclipse-temurin:25-jre-noble
LABEL authors="svku0919"
ARG JAR_FILE=target/cash-app.jar
COPY ${JAR_FILE} cash-app.jar
ENTRYPOINT ["java","-jar","/cash-app.jar"]