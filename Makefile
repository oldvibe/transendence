
# ============================================================================
# AtlasMatch — Development stack
#
#   make            start everything
#   make up         start PostgreSQL + API + Angular + Caddy
#   make down       stop everything
#   make restart    restart containers
#   make build      rebuild images
#   make logs       follow logs (make logs SERVICE=api)
#   make ps         list containers
#   make status     show services and database status
#   make db-reset   reset database and rebuild with Flyway
#   make verify     verify database and HTTPS endpoints
#   make clean      remove containers and local images
#   make help       show commands
#
# Requires: Docker Compose v2 and GNU Make
# ============================================================================

SHELL := /bin/sh

COMPOSE ?= docker compose
DC := $(COMPOSE)

# Load optional environment variables.
-include .env
export

# Development defaults.
POSTGRES_DB ?= atlas
POSTGRES_USER ?= atlas
POSTGRES_PASSWORD ?= atlas
POSTGRES_PORT ?= 5432
SPRING_PROFILES_ACTIVE ?= dev

.DEFAULT_GOAL := up

.PHONY: help up down stop restart build logs ps status db-reset verify clean check-ports banner

# ------------------------------------------------------------------ helpers --

define wait_healthy
	@printf '   waiting for %-8s' "$(1)"; \
	cid=$$($(DC) ps -q $(1) 2>/dev/null); \
	if [ -z "$$cid" ]; then printf ' ✖ not running\n'; exit 1; fi; \
	deadline=$$(( $$(date +%s) + $(if $(2),$(2),120) )); \
	st=starting; \
	while [ $$(date +%s) -lt $$deadline ]; do \
	  st=$$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$$cid" 2>/dev/null); \
	  if [ "$$st" = healthy ] || [ "$$st" = running ]; then \
	    printf ' ✔ %s\n' "$$st"; break; \
	  fi; \
	  printf '.'; sleep 1; \
	done; \
	if [ "$$st" != healthy ] && [ "$$st" != running ]; then \
	  printf ' ✖ (%s) — run: make logs SERVICE=$(1)\n' "$$st"; exit 1; \
	fi
endef

# ------------------------------------------------------------------- commands --

help:
	@printf '\nAtlasMatch — available commands\n\n'
	@printf '  make              start the complete stack\n'
	@printf '  make up           start PostgreSQL, API, Angular and Caddy\n'
	@printf '  make down         stop the stack (keeps volumes)\n'
	@printf '  make restart      restart all containers\n'
	@printf '  make build        rebuild Docker images\n'
	@printf '  make logs         follow all logs (SERVICE=db|api|web|caddy)\n'
	@printf '  make ps           list containers\n'
	@printf '  make status       containers + PostgreSQL/Flyway status\n'
	@printf '  make verify       verify database and HTTPS endpoints\n'
	@printf '  make db-reset     delete volumes and rebuild database from V1\n'
	@printf '  make clean        remove containers and local images\n'
	@printf '\n  URLs:\n'
	@printf '    Frontend       https://localhost\n'
	@printf '    Backend        https://localhost/api/...\n'
	@printf '    WebSocket      wss://localhost/ws\n'
	@printf '    PostgreSQL     localhost:%s (local development only)\n\n' "$(POSTGRES_PORT)"

# Check ports used by this stack.
check-ports:
	@if command -v ss >/dev/null 2>&1; then \
	  ours=" $$(($(DC) port db 5432 2>/dev/null; \
	    $(DC) port caddy 80 2>/dev/null; \
	    $(DC) port caddy 443 2>/dev/null) | sed -n 's/.*://p' | tr '\n' ' ') "; \
	  for pair in "POSTGRES_PORT $(POSTGRES_PORT)" "HTTP_PORT 80" "HTTPS_PORT 443"; do \
	    set -- $$pair; \
	    if ss -tlnH "sport = :$$2" 2>/dev/null | grep -q .; then \
	      case "$$ours" in \
	        *" $$2 "*) : ;; \
	        *) printf '\n✖ Port %s is already in use (%s).\n' "$$2" "$$1"; \
	           printf '  Stop the process using it, or change POSTGRES_PORT in .env.\n'; \
	           exit 1 ;; \
	      esac; \
	    fi; \
	  done; \
	fi

# ----------------------------------------------------------------------- up --

up:
	@printf '\n▶ Starting AtlasMatch...\n'
	@$(DC) up -d --build
	$(call wait_healthy,db)
	$(call wait_healthy,api,180)
	$(call wait_healthy,web)
	$(call wait_healthy,caddy)
	@$(MAKE) --no-print-directory banner

banner:
	@printf '\n✔ AtlasMatch is up.\n\n'
	@printf '   Frontend    https://localhost\n'
	@printf '   Backend     https://localhost/api/...\n'
	@printf '   WebSocket   wss://localhost/ws\n'
	@printf '   PostgreSQL  localhost:%s (db "%s", user "%s")\n' \
		"$(POSTGRES_PORT)" "$(POSTGRES_DB)" "$(POSTGRES_USER)"
	@printf '\n   make status   service + database status\n'
	@printf '   make logs     follow logs\n'
	@printf '   make down     stop the stack\n\n'

# ---------------------------------------------------------------------- down --

down:
	@printf '\n▶ Stopping AtlasMatch...\n'
	@$(DC) down --remove-orphans
	@printf '✔ Stopped. Volumes are kept.\n'

stop: down

restart:
	@$(DC) restart

build:
	@$(DC) build

logs:
	@$(DC) logs -f --tail=100 $(SERVICE)

ps:
	@$(DC) ps

# --------------------------------------------------------------------- status --

status:
	@$(DC) ps
	@printf '\nPostgreSQL\n'
	@if [ -n "$$($(DC) ps -q db)" ]; then \
	  $(DC) exec -T db sh -c \
	    'pg_isready -U "$$POSTGRES_USER" -d "$$POSTGRES_DB"' || true; \
	  if $(DC) exec -T db psql -U "$(POSTGRES_USER)" -d "$(POSTGRES_DB)" \
	    -tAc "SELECT 1 FROM flyway_schema_history LIMIT 1" >/dev/null 2>&1; then \
	    $(DC) exec -T db psql -U "$(POSTGRES_USER)" -d "$(POSTGRES_DB)" \
	      -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank"; \
	  else \
	    printf '   Flyway migrations not found yet.\n'; \
	  fi; \
	else \
	  printf '   ✖ Database is not running. Run: make\n'; \
	fi

# ------------------------------------------------------------------- db-reset --

db-reset:
	@printf '\n▶ Resetting AtlasMatch database (all database data will be lost)...\n'
	@$(DC) down -v --remove-orphans
	@$(MAKE) --no-print-directory up
	@$(MAKE) --no-print-directory verify

# ---------------------------------------------------------------------- verify --

verify:
	@printf '\n▶ Verifying AtlasMatch infrastructure\n\n'

	@printf 'Containers\n'
	@$(DC) ps

	@printf '\nContainer health\n'
	$(call wait_healthy,db)
	$(call wait_healthy,api)
	$(call wait_healthy,web)
	$(call wait_healthy,caddy)

	@printf '\nFlyway migrations\n'
	@if $(DC) exec -T db psql -U "$(POSTGRES_USER)" -d "$(POSTGRES_DB)" \
	  -tAc "SELECT 1 FROM flyway_schema_history LIMIT 1" >/dev/null 2>&1; then \
	  $(DC) exec -T db psql -U "$(POSTGRES_USER)" -d "$(POSTGRES_DB)" \
	    -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank"; \
	  bad=$$($(DC) exec -T db psql -U "$(POSTGRES_USER)" -d "$(POSTGRES_DB)" \
	    -tAc "SELECT count(*) FROM flyway_schema_history WHERE success = false"); \
	  if [ "$$bad" != "0" ]; then \
	    printf '   ✖ %s migration(s) failed\n' "$$bad"; exit 1; \
	  fi; \
	  printf '   ✔ Flyway migrations successful\n'; \
	else \
	  printf '   ✖ flyway_schema_history is missing\n'; exit 1; \
	fi

	@printf '\nHTTPS endpoints\n'
	@if command -v curl >/dev/null 2>&1; then \
	  code=$$(curl -ksS -o /dev/null -w '%{http_code}' \
	    --max-time 15 https://localhost/ 2>/dev/null || echo 000); \
	  if [ "$$code" != "200" ]; then \
	    printf '   ✖ Frontend returned HTTP %s\n' "$$code"; exit 1; \
	  fi; \
	  printf '   ✔ Frontend HTTPS: HTTP %s\n' "$$code"; \
	  for path in /api/v1/cities /api/v1/matches /api/v1/hotels \
	    /api/v1/restaurants /api/v1/transport /api/v1/places; do \
	    endpoint_code=$$(curl -ksS -o /dev/null -w '%{http_code}' \
	      --max-time 15 "https://localhost$$path" 2>/dev/null || echo 000); \
	    if [ "$$endpoint_code" != "200" ]; then \
	      printf '   ✖ %s returned HTTP %s\n' "$$path" "$$endpoint_code"; exit 1; \
	    fi; \
	    printf '   ✔ %s returned HTTP 200\n' "$$path"; \
	  done; \
	else \
	  printf '   ✖ curl is required for HTTPS verification\n'; exit 1; \
	fi

	@printf '\n✔ Verification finished.\n\n'

# ----------------------------------------------------------------------- clean --

clean:
	@printf '\n▶ Removing AtlasMatch containers and local images...\n'
	@$(DC) down --remove-orphans --rmi local
	@printf '✔ Cleaned. Source files and volumes are kept.\n'
	@printf '  Run make to start everything again.\n'
