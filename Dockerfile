FROM farao/farao-computation-base:1.9.0

ARG JAR_FILE=csa-runner-app/target/*.jar
COPY ${JAR_FILE} app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70.0 -XX:InitialRAMPercentage=50.0"

ENTRYPOINT ["java", "$JAVA_OPTS",  "-jar", "/app.jar"]