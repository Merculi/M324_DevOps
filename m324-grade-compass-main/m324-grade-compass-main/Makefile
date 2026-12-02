SONAR_HOST_URL ?= http://sonarqube:9000
SONAR_NETWORK ?= sonar-net
BACKEND_IMAGE = grade-compass-backend:latest
export SONAR_HOST_URL SONAR_TOKEN

ifeq ($(OS),Windows_NT)
MVN = mvn.cmd
DOCKER = docker.exe
linting: export MSYS2_ARG_CONV_EXCL = type=bind
else
MVN = mvn
DOCKER = docker
linting: SCANNER_USER = --user "$$(id -u):$$(id -g)" --env SONAR_USER_HOME=/tmp/.sonar
endif

.DEFAULT_GOAL := test
.PHONY: test clean coverage linting docker docker-clean docker-frontend
test:
	$(MVN) -f backend/pom.xml test

clean:
	$(MVN) -f backend/pom.xml clean

coverage: test
	$(MVN) -f backend/pom.xml dependency:copy-dependencies -DoutputDirectory=target/dependency

linting: coverage
	$(DOCKER) run --rm --network "$(SONAR_NETWORK)" $(SCANNER_USER) \
		--env SONAR_HOST_URL --env SONAR_TOKEN \
		--mount "type=bind,source=.,target=/usr/src" \
		sonarsource/sonar-scanner-cli

docker:
	$(DOCKER) build -t $(BACKEND_IMAGE) backend

docker-frontend:
	$(DOCKER) build -t grade-compass-frontend:latest frontend

docker-clean:
	@if $(DOCKER) container inspect notenkompass-backend >/dev/null 2>&1; then $(DOCKER) rm -f notenkompass-backend; fi
	$(DOCKER) compose -f backend/compose.yaml down
	@if $(DOCKER) image inspect $(BACKEND_IMAGE) >/dev/null 2>&1; then $(DOCKER) image rm $(BACKEND_IMAGE); fi
