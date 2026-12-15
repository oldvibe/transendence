COMPOSE ?= docker compose

-include .env
export

# Two-factor authentication needs a key, so the first start creates one in .env.
ifneq ($(filter up backend frontend,$(or $(MAKECMDGOALS),up)),)
ifeq ($(strip $(APP_2FA_ENCRYPTION_KEY)),)
APP_2FA_ENCRYPTION_KEY := $(shell sh scripts/ensure-2fa-key.sh)
endif
endif

# Default configuration
POSTGRES_PORT ?= 5431
HTTP_PORT ?= 8081
HTTPS_PORT ?= 4200

FRONTEND_URL := https://localhost:$(HTTPS_PORT)
BACKEND_URL := http://localhost:$(HTTP_PORT)

.DEFAULT_GOAL := up

.PHONY: help frontend backend up down clean logs ps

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

frontend:
	@echo ""
	@echo "Starting AtlasMatch frontend..."
	@$(COMPOSE) up -d --build web caddy
	@echo ""
	@echo "Frontend: $(FRONTEND_URL)"
	@echo ""

backend:
	@echo ""
	@echo "Starting AtlasMatch backend..."
	@$(COMPOSE) up -d --build db api caddy
	@echo ""
	@echo "Backend: $(FRONTEND_URL)/api"
	@echo "WebSocket: wss://localhost:$(HTTPS_PORT)/ws"
	@echo "Database: localhost:$(POSTGRES_PORT)"
	@echo ""

up:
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
