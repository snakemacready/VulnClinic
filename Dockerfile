# INTENTIONALLY VULNERABLE TEST APPLICATION. Build and run only in an isolated lab.
#
# Behind a TLS-inspecting proxy, pass the URL of your proxy's CA chain (PEM) so npm and Maven trust it:
#   docker build --build-arg CA_CERT_URL=<url-to-ca-chain.pem> -t vulnclinic:lab .
# Leave CA_CERT_URL unset on an open network.

# ---- 1. React front end ----
FROM node:22-alpine AS web
ARG CA_CERT_URL=""
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json* ./
RUN if [ -n "$CA_CERT_URL" ]; then \
      wget -q -O /extra-ca.pem "$CA_CERT_URL" && export NODE_EXTRA_CA_CERTS=/extra-ca.pem; \
    fi; \
    npm install --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# ---- 2. Spring Boot back end (serves the built front end as static files) ----
FROM maven:3.9-eclipse-temurin-17 AS api
ARG CA_CERT_URL=""
RUN if [ -n "$CA_CERT_URL" ]; then \
      curl --silent --fail "$CA_CERT_URL" -o /tmp/extra-chain.pem && \
      csplit -s -z -f /tmp/extra-cert- /tmp/extra-chain.pem '/-----BEGIN CERTIFICATE-----/' '{*}' && \
      for f in /tmp/extra-cert-*; do \
        keytool -importcert -noprompt -cacerts -storepass changeit -alias "extra-$(basename "$f")" -file "$f"; \
      done; \
    fi
WORKDIR /api
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -q -B -DskipTests package

# ---- 3. Runtime ----
FROM eclipse-temurin:17-jre
RUN useradd --system --uid 1001 --home-dir /app clinic
WORKDIR /app
COPY --from=api /api/target/vulnclinic.jar app.jar
RUN mkdir -p /app/data && chown -R clinic:clinic /app
USER clinic
ENV LAB_DATA_DIR=/app/data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
