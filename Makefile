COMPOSE ?= docker compose

-include .env
export

# No secret is stored in the repository: the first start creates them in .env.
ifneq ($(filter up backend frontend,$(or $(MAKECMDGOALS),up)),)
ifeq ($(strip $(POSTGRES_PASSWORD)),)
POSTGRES_PASSWORD := $(shell sh scripts/ensure-secret.sh POSTGRES_PASSWORD)
endif
ifeq ($(strip $(APP_2FA_ENCRYPTION_KEY)),)
APP_2FA_ENCRYPTION_KEY := $(shell sh scripts/ensure-secret.sh APP_2FA_ENCRYPTION_KEY)
endif
endif

# Default configuration
POSTGRES_PORT ?= 5431
HTTP_PORT ?= 8081
HTTPS_PORT ?= 4200

FRONTEND_URL := https://localhost:$(HTTPS_PORT)
BACKEND_URL := http://localhost:$(HTTP_PORT)

.DEFAULT_GOAL := up

.PHONY: help frontend backend up down clean logs ps db

help:
	@echo ""
	@echo "AtlasMatch - Available Commands"
	@echo ""
	@echo "  make frontend   Start frontend only"
	@echo "  make backend    Start database and backend"
	@echo "  make            Start everything"
	@echo "  make up         Start everything"
	@echo "  make down       Stop containers (keep data and images)"
	@echo "  make clean      Remove containers, volumes and images"
	@echo "  make logs       Follow application logs"
	@echo "  make ps         Show running containers"
	@echo "  make help       Show this help"
	@echo ""

# Starts PostgreSQL first, so its password matches .env before the API connects.
db:
	@$(COMPOSE) up -d db
	@sh scripts/sync-db-password.sh "$(COMPOSE)"

frontend: db
	@echo ""
	@echo "Starting AtlasMatch frontend..."
	@$(COMPOSE) up -d --build web caddy
	@echo ""
	@echo "Frontend: $(FRONTEND_URL)"
	@echo ""

backend: db
	@echo ""
	@echo "Starting AtlasMatch backend..."
	@$(COMPOSE) up -d --build db api caddy
	@echo ""
	@echo "Backend: $(FRONTEND_URL)/api"
	@echo "WebSocket: wss://localhost:$(HTTPS_PORT)/ws"
	@echo "Database: localhost:$(POSTGRES_PORT)"
	@echo ""

up: db
	@echo ""
	@echo "Starting AtlasMatch..."
	@$(COMPOSE) up -d --build
	@echo ""
	@echo "AtlasMatch is running!"
	@echo ""
	@echo "Frontend:  $(FRONTEND_URL)"
	@echo "Backend:   $(FRONTEND_URL)/api"
	@echo "WebSocket: wss://localhost:$(HTTPS_PORT)/ws"
	@echo "Database:  localhost:$(POSTGRES_PORT)"
	@echo ""

down:
	@echo ""
	@echo "Stopping AtlasMatch..."
	@$(COMPOSE) down --remove-orphans
	@echo "AtlasMatch stopped. Data and images are preserved."
	@echo ""

clean:
	@echo ""
	@echo "Removing AtlasMatch containers, volumes and images..."
	@$(COMPOSE) down --remove-orphans --volumes --rmi all
	@echo "AtlasMatch completely cleaned."
	@echo ""

logs:
	@$(COMPOSE) logs -f --tail=100 $(SERVICE)


ps:
	@$(COMPOSE) ps
