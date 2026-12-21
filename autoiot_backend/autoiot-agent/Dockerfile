FROM eclipse-temurin:17-jre-jammy

RUN useradd --system --uid 10001 --create-home autoiot
WORKDIR /app

COPY target/autoiot-agent-1.0.0-SNAPSHOT.jar /app/agent.jar

RUN mkdir -p /var/lib/autoiot-agent && chown -R autoiot:autoiot /var/lib/autoiot-agent

USER autoiot
VOLUME ["/var/lib/autoiot-agent"]

ENTRYPOINT ["java", "-Xms32m", "-Xmx64m", "-XX:MaxMetaspaceSize=64m", "-jar", "/app/agent.jar", "--config", "/etc/autoiot/agent.properties"]
