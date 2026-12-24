# Runs the Frontline claim API test suite in a container.
# The API is NOT inside this image: the tests call it over HTTP at API_BASE_URI.
#
# Build:  docker build -t frontline-api-tests .
# Run (Windows/Mac, API running on your laptop):
#   docker run --rm -e API_BASE_URI=http://host.docker.internal:8080 -e STAFF_TOKEN=local-staff-token \
#     -v "${PWD}/target:/suite/target" frontline-api-tests
# Run (Linux / GitHub Actions):
#   docker run --rm --network host -e API_BASE_URI=http://localhost:8080 -e STAFF_TOKEN=ci-staff-token \
#     -v "$PWD/target:/suite/target" frontline-api-tests
#
# If any test fails, "mvn test" exits non-zero, so "docker run" exits non-zero too (the pipeline goes red).

FROM maven:3.9.11-eclipse-temurin-21

WORKDIR /suite

# 1. Dependencies first, in their own layer: they are downloaded again only when pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# 2. Then the tests themselves.
COPY src ./src
RUN mvn -B -q test-compile

# Defaults; override with -e at "docker run".
ENV API_BASE_URI=http://host.docker.internal:8080

ENTRYPOINT ["mvn", "-B", "test"]
