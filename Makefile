# Colors for prettier output
GREEN := \033[0;32m
NC := \033[0m

# Default target
.DEFAULT_GOAL := help

.PHONY: help tests env

# ------------------------
# Help
# ------------------------
help:
	@echo "${GREEN}Available targets:${NC}"
	@echo "  tests                      Run tests"
	@echo "  env                        Setup containerized environment"
	@echo "  app                        Deploy app container locally"
	@echo "  teardown                   Teardown environment"

# ------------------------
# Run tests
# ------------------------
tests:
	./mvnw clean verify

# ------------------------
# Setup environment
# ------------------------
env:
	docker compose down || true
	./mvnw clean -DskipTests spring-boot:build-image
	docker compose up -d

# ------------------------
# Deploy app container
# ------------------------
app:
	./mvnw clean -DskipTests spring-boot:build-image
	docker compose up -d app --force-recreate

# ------------------------
# Teardown environment
# ------------------------
teardown:
	docker compose down