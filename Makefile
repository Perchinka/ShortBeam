SHELL := /usr/bin/zsh

DC ?= docker compose -f docker-compose.local.yaml

.PHONY: help build up down restart logs prune db-up db-down db-logs db-psql run-local clean

help: ## Show this help message
	@echo "Make targets:"
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  %-15s %s\n", $$1, $$2}'

# --- Docker Compose ---

build: ## Build services (pull latest base images)
	$(DC) build --pull --parallel

up: ## Start services in background
	$(DC) up -d --remove-orphans
	$(DC) ps

down: ## Stop and remove services
	$(DC) down --remove-orphans

restart: ## Recreate containers
	$(MAKE) down
	$(MAKE) build
	$(MAKE) up

logs: ## Tail service logs
	$(DC) logs -f --tail=100

prune: ## Remove stopped containers, networks, images
	docker system prune -af

# --- Database Management ---

db-up: ## Start only Postgres via docker-compose (detached)
	$(DC) up -d postgres
	$(DC) ps

db-down: ## Stop and remove Postgres
	$(DC) down -v

db-logs: ## Tail Postgres logs
	$(DC) logs -f postgres

db-psql: ## Open psql shell into Postgres container
	$(DC) exec postgres psql -U postgres -d postgres

# --- Local Development ---

run-local: ## Run app locally using gradlew (connects to localhost DB)
	ENV= ./gradlew :app:run

clean: ## Clean Gradle build
	./gradlew clean
