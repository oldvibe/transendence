
# ============================================================================
# AtlasMatch — Development Stack
#
#   make            start everything
#   make up         start PostgreSQL + API + Angular + Caddy
#   make down       stop everything
#   make restart    restart containers
#   make build      rebuild images
#   make logs       follow logs (make logs SERVICE=api)
#   make ps         list containers
#   make status     show services and migration status
#   make db-reset   reset database and rebuild with Flyway
#   make verify     verify database and HTTPS endpoints
#   make check-ports check configured host ports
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

# ------------------------------------------------------------------ defaults --

POSTGRES_DB ?= atlas
POSTGRES_USER ?= atlas
POSTGRES_PASSWORD ?= atlas
POSTGRES_PORT ?= 5432

HTTP_PORT ?= 8081
HTTPS_PORT ?= 4200

SPRING_PROFILES_ACTIVE ?= dev

HTTPS_URL := https://localhost:$(HTTPS_PORT)
HTTP_URL := http://localhost:$(HTTP_PORT)

.DEFAULT_GOAL := up

.PHONY: help up down stop restart build logs ps status db-reset verify clean check-ports banner

# ------------------------------------------------------------------ helpers --

define wait_running
	@printf '   waiting for %-8s' "$(1)"; \
	cid=$$($(DC) ps -q $(1) 2>/dev/null); \
	if [ -z "$$cid" ]; then \
	  printf ' ✖ container not found\n'; exit 1; \
	fi; \
	deadline=$$(( $$(date +%s) + $(if $(2),$(2),120) )); \
	st=starting; \
	while [ $$(date +%s) -lt $$deadline ]; do \
	  st=$$(docker inspect -f '{{.State.Status}}' "$$cid" 2>/dev/null); \
	  if [ "$$st" = running ]; then \
	    printf ' ✔ %s\n' "$$st"; break; \
	  fi; \
	  printf '.'; sleep 1; \
	done; \
	if [ "$$st" != running ]; then \
	  printf ' ✖ (%s) — run: make logs SERVICE=$(1)\n' "$$st"; \
	  exit 1; \
	fi
endef

# ----------------------------------------------------------------------- help --

help:
	@printf '\nAtlasMatch — available commands\n\n'
	@printf '  make              start the complete stack\n'
	@printf '  make up           start PostgreSQL, API, Angular and Caddy\n'
	@printf '  make down         stop the stack (keeps volumes)\n'
	@printf '  make restart      restart all containers\n'
	@printf '  make build        rebuild Docker images\n'
	@printf '  make logs         follow all logs (SERVICE=db|api|web|caddy)\n'
	@printf '  make ps           list containers\n'
	@printf '  make status       containers + Flyway migration status\n'
	@printf '  make verify       verify database and HTTPS endpoints\n'
	@printf '  make check-ports  check configured host ports\n'
	@printf '  make db-reset     reset database and rebuild from V1\n'
	@printf '  make clean        remove containers and local images\n'
	@printf '\nURLs:\n'
	@printf '  Frontend    %s\n' "$(HTTPS_URL)"
	@printf '  Backend     %s/api/...\n' "$(HTTPS_URL)"
	@printf '  WebSocket   %s/ws (WSS)\n' "$(HTTPS_URL)"
	@printf '  HTTP        %s\n' "$(HTTP_URL)"
	@printf '  PostgreSQL  localhost:%s\n\n' "$(POSTGRES_PORT)"

# ------------------------------------------------------------------ check ports --

check-ports:
	@printf '\n▶ Checking configured host ports\n\n'
	@if command -v ss >/dev/null 2>&1; then \
	  for pair in \
	    "PostgreSQL $(POSTGRES_PORT)" \
	    "HTTP $(HTTP_PORT)" \
	    "HTTPS $(HTTPS_PORT)"; do \
	    set -- $$pair; \
	    label=$$1; port=$$2; \
	    if ss -H -ltn "sport = :$$port" 2>/dev/null | grep -q .; then \
	      printf '   ⚠ %s port %s is already occupied (TCP)\n' "$$label" "$$port"; \
	    else \
	      printf '   ✔ %s port %s is available (TCP)\n' "$$label" "$$port"; \
	    fi; \
	  done; \
	  if ss -H -lun "sport = :$(HTTPS_PORT)" 2>/dev/null | grep -q .; then \
	    printf '   ⚠ HTTPS port %s is already occupied (UDP)\n' "$(HTTPS_PORT)"; \
	  else \
	    printf '   ✔ HTTPS port %s is available (UDP)\n' "$(HTTPS_PORT)"; \
	  fi; \
	else \
	  printf '   ⚠ ss command unavailable; skipping port checks\n'; \
	fi

# -------------------------------------------------------------------------- up --

up:
	@printf '\n▶ Starting AtlasMatch...\n'
	@$(DC) up -d --build
	$(call wait_running,db)
	$(call wait_running,api,180)
	$(call wait_running,web)
	$(call wait_running,caddy)
	@$(MAKE) --no-print-directory banner

banner:
	@printf '\n✔ AtlasMatch is up.\n\n'
	@printf '   Frontend    %s\n' "$(HTTPS_URL)"
	@printf '   Backend     %s/api/...\n' "$(HTTPS_URL)"
	@printf '   WebSocket   %s/ws (WSS)\n' "$(HTTPS_URL)"
	@printf '   HTTP        %s\n' "$(HTTP_URL)"
	@printf '   PostgreSQL  localhost:%s (db "%s", user "%s")\n' \
		"$(POSTGRES_PORT)" "$(POSTGRES_DB)" "$(POSTGRES_USER)"
	@printf '\n   make status   service + migration status\n'
	@printf '   make logs     follow logs\n'
	@printf '   make down     stop the stack\n\n'

# ------------------------------------------------------------------------ down --

down:
	@printf '\n▶ Stopping AtlasMatch...\n'
	@$(DC) down --remove-orphans
	@printf '✔ Stopped. Volumes are kept.\n'

stop: down

# ---------------------------------------------------------------------- restart --

restart:
	@$(DC) restart
	@printf '\n✔ Containers restarted.\n'

# ------------------------------------------------------------------------- build --

build:
	@$(DC) build

# -------------------------------------------------------------------------- logs --

logs:
	@$(DC) logs -f --tail=100 $(SERVICE)

# ---------------------------------------------------------------------------- ps --

ps:
	@$(DC) ps

# ------------------------------------------------------------------------- status --

status:
	@printf '\nContainers\n'
	@$(DC) ps
	@printf '\nFlyway migrations\n'
	@if [ -n "$$($(DC) ps -q db)" ]; then \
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

# ---------------------------------------------------------------------- db-reset --

db-reset:
	@printf '\n▶ Resetting AtlasMatch database...\n'
	@printf '⚠ All PostgreSQL data will be permanently deleted.\n'
	@$(DC) down --remove-orphans
	@docker volume rm atlasmatch_atlas_pgdata
	@$(MAKE) --no-print-directory up
	@$(MAKE) --no-print-directory verify

# ------------------------------------------------------------------------- verify --

verify:
	@printf '\n▶ Verifying AtlasMatch infrastructure\n\n'

	@printf 'Containers\n'
	@$(DC) ps

	@printf '\nContainers running\n'
	$(call wait_running,db)
	$(call wait_running,api)
	$(call wait_running,web)
	$(call wait_running,caddy)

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
	  deadline=$$(( $$(date +%s) + 180 )); \
	  while :; do \
	    code=$$(curl -ksS -o /dev/null -w '%{http_code}' \
	      --max-time 15 "$(HTTPS_URL)/" 2>/dev/null || true); \
	    [ "$$code" = "200" ] && break; \
	    [ $$(date +%s) -ge $$deadline ] && break; \
	    sleep 3; \
	  done; \
	  if [ "$$code" != "200" ]; then \
	    printf '   ✖ Frontend returned HTTP %s\n' "$$code"; exit 1; \
	  fi; \
	  printf '   ✔ Frontend HTTPS: HTTP %s\n' "$$code"; \
	  endpoint_code=$$(curl -ksS -o /dev/null -w '%{http_code}' \
	    --max-time 15 "$(HTTPS_URL)/api/v1/cities" 2>/dev/null || true); \
	  case "$$endpoint_code" in \
	    000|502|503|504) \
	      printf '   ✖ Backend proxy returned HTTP %s\n' "$$endpoint_code"; \
	      exit 1 ;; \
	    *) \
	      printf '   ✔ Backend proxy reachable: HTTP %s\n' "$$endpoint_code" ;; \
	  esac; \
	else \
	  printf '   ✖ curl is required for HTTPS verification\n'; exit 1; \
	fi

	@printf '\n✔ Verification finished.\n\n'

# -------------------------------------------------------------------------- clean --

clean:
	@printf '\n▶ Removing AtlasMatch containers and local images...\n'
	@$(DC) down --remove-orphans --rmi local
	@printf '✔ Cleaned. Volumes are kept.\n'
	@printf '  Run make to start everything again.\n'
