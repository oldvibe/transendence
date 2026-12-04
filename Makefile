# ============================================================================
#  AtlasMatch — one entry point for the whole development stack.
#
#    make            start PostgreSQL + backend + frontend  (same as `make up`)
#    make up         start the complete stack
#    make down       stop the stack (keeps the database volume)
#    make logs       follow service logs       (make logs SERVICE=api)
#    make status     show service + database status
#    make db-reset   delete the database volume and rebuild it from Flyway V1
#    make verify     check database, migrations, seed data and endpoints
#    make clean      remove containers/images built here (keeps source + data)
#    make help       list every command
#
#  Requires: Docker (Desktop or Engine) with Compose v2, and GNU Make.
#  Nothing in this file depends on a username, home directory or absolute path.
# ============================================================================

SHELL := /bin/sh
COMPOSE ?= docker compose
DC := $(COMPOSE)

# Values from .env (if present) and from the environment / command line.
# They are exported so `make up API_PORT=9090` reaches docker compose too.
# Compose also reads .env by itself — this just keeps the two in sync.
-include .env
export

# Development defaults, identical to docker-compose.yml. Used only for messages
# and for the verification queries in `make verify`.
POSTGRES_DB ?= atlas
POSTGRES_USER ?= atlas
POSTGRES_PASSWORD ?= atlas
POSTGRES_PORT ?= 5432
API_PORT ?= 8080
WEB_PORT ?= 4200
PROMETHEUS_PORT ?= 9090
GRAFANA_PORT ?= 3000
SPRING_PROFILES_ACTIVE ?= dev

.DEFAULT_GOAL := up
.PHONY: help up down stop restart build logs ps status db-reset verify clean check-ports

# ------------------------------------------------------------------ helpers --
# wait_healthy <compose service> [timeout_seconds]: block until the container is
# HEALTHY (not merely running — during start_period a container reports running
# while the app inside is still booting). 1s polling keeps detection fast.
define wait_healthy
	@printf '   waiting for %-8s' "$(1)"; \
	cid=$$( $(DC) ps -q $(1) 2>/dev/null ); \
	if [ -z "$$cid" ]; then printf ' ✖ not running\n'; exit 1; fi; \
	deadline=$$(( $$(date +%s) + $(if $(2),$(2),120) )); \
	st=starting; \
	while [ $$(date +%s) -lt $$deadline ]; do \
	  st=$$( docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$$cid" 2>/dev/null ); \
	  if [ "$$st" = healthy ] || [ "$$st" = running ]; then printf ' ✔ %s\n' "$$st"; break; fi; \
	  printf '.'; sleep 1; \
	done; \
	if [ "$$st" != healthy ] && [ "$$st" != running ]; then \
	  printf ' ✖ (%s) — run: make logs SERVICE=$(1)\n' "$$st"; exit 1; \
	fi
endef

# ------------------------------------------------------------------- commands --
help:
	@printf '\nAtlasMatch — available commands\n\n'
	@printf '  make              start PostgreSQL + backend + frontend (default)\n'
	@printf '  make up           same as `make`\n'
	@printf '  make down         stop the stack (keeps the database)\n'
	@printf '  make restart      restart the running containers\n'
	@printf '  make build        rebuild the backend/frontend images\n'
	@printf '  make logs         follow all logs   (SERVICE=db|api|web for one)\n'
	@printf '  make ps           list containers   (docker compose ps)\n'
	@printf '  make status       containers + PostgreSQL/Flyway status\n'
	@printf '  make verify       full check: migrations, tables, seed data, endpoints\n'
	@printf '  make db-reset     wipe the database volume and rebuild from V1\n'
	@printf '  make clean        remove containers/images built here\n'
	@printf '\n  Ports: web $(WEB_PORT) · api $(API_PORT) · postgres $(POSTGRES_PORT)\n'
	@printf '         prometheus $(PROMETHEUS_PORT) · grafana $(GRAFANA_PORT)\n\n'

# Start everything. The database is started FIRST (it becomes healthy in a few
# seconds) while the two images build in the background, instead of building
# everything up front and only then booting PostgreSQL. `--build` keeps the
# images in sync with the sources; the wait steps make sure PostgreSQL is really
# healthy before the API migrates.
up: check-ports
	@printf '\n▶ Starting AtlasMatch (PostgreSQL + backend + frontend)...\n'
	@$(DC) up -d db
	@$(DC) up -d --build api web
	$(call wait_healthy,db)
	$(call wait_healthy,api,180)
	@$(MAKE) --no-print-directory banner

# Fail fast (in ~1s) with the exact fix instead of a cryptic Docker error after
# the build, when a host PostgreSQL or another app already owns a port. Ports
# already published by THIS stack's containers are exempt, so re-running `make`
# while the stack is up stays idempotent.
check-ports:
	@if command -v ss >/dev/null 2>&1; then \
	  ours=" $$( ( $(DC) port db 5432 2>/dev/null; $(DC) port api 8080 2>/dev/null; $(DC) port web 4200 2>/dev/null; $(DC) port grafana 3000 2>/dev/null ) | sed -n 's/.*://p' | tr '\n' ' ' ) "; \
	  for pair in "POSTGRES_PORT $(POSTGRES_PORT)" "API_PORT $(API_PORT)" "WEB_PORT $(WEB_PORT)" "GRAFANA_PORT $(GRAFANA_PORT)"; do \
	    set -- $$pair; \
	    if ss -tlnH "sport = :$$2" 2>/dev/null | grep -q .; then \
	      case "$$ours" in \
	        *" $$2 "*) : ;; \
	        *) printf '\n✖ Port %s is already in use on this machine (%s).\n' "$$2" "$$1"; \
	           printf '  Fix: put %s=<free port> in .env (see .env.example), then run make again.\n' "$$1"; \
	           exit 1 ;; \
	      esac; \
	    fi; \
	  done; \
	fi

banner:
	@printf '\n✔ AtlasMatch is up.\n\n'
	@printf '   Frontend    http://localhost:%s\n' "$(WEB_PORT)"
	@printf '   Backend     http://localhost:%s\n' "$(API_PORT)"
	@printf '   PostgreSQL  localhost:%s   (db "%s", user "%s")\n' "$(POSTGRES_PORT)" "$(POSTGRES_DB)" "$(POSTGRES_USER)"
	@printf '   Health      http://localhost:%s/actuator/health\n' "$(API_PORT)"
	@printf '   Prometheus  http://localhost:%s\n' "$(PROMETHEUS_PORT)"
	@printf '   Grafana     http://localhost:%s\n' "$(GRAFANA_PORT)"
	@printf '   make status   service + database status\n'
	@printf '   make logs     follow logs        make down   stop\n\n'

down:
	@printf '\n▶ Stopping AtlasMatch...\n'
	@$(DC) down --remove-orphans
	@printf '✔ Stopped. The database volume is kept — `make db-reset` wipes it.\n'

stop: down

restart:
	@$(DC) restart

build:
	@$(DC) build

logs:
	@$(DC) logs -f --tail=100 $(SERVICE)

ps:
	@$(DC) ps

# What is running + is the database migrated?
status:
	@$(DC) ps
	@printf '\nPostgreSQL\n'
	@if [ -n "$$( $(DC) ps -q db )" ]; then \
	  $(DC) exec -T db sh -c 'pg_isready -U "$$POSTGRES_USER" -d "$$POSTGRES_DB"' || true; \
	  if $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -tAc "SELECT 1 FROM flyway_schema_history LIMIT 1" >/dev/null 2>&1; then \
	    $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) \
	      -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank"; \
	  else \
	    printf '   flyway_schema_history does not exist yet (the API has not migrated).\n'; \
	  fi; \
	else \
	  printf '   ✖ db container is not running — run: make\n'; \
	fi

# Wipe the database volume, recreate the container and let Flyway rebuild the
# schema from V1 — the exact path a new developer takes.
db-reset:
	@printf '\n▶ Removing the database volume (all data will be lost)...\n'
	@$(DC) down -v --remove-orphans
	@$(MAKE) --no-print-directory up
	@$(MAKE) --no-print-directory verify

# Full acceptance check: services, migrations, tables, seed data, endpoints.
verify:
	@printf '\n▶ Verifying AtlasMatch infrastructure\n\n'
	@printf 'Containers\n'
	@$(DC) ps
	@printf '\nBootstrap\n'
	$(call wait_healthy,db)
	$(call wait_healthy,api)
	@printf '\nFlyway\n'
	@if $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -tAc "SELECT 1 FROM flyway_schema_history LIMIT 1" >/dev/null 2>&1; then \
	  $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) \
	    -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank"; \
	  bad=$$( $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -tAc "SELECT count(*) FROM flyway_schema_history WHERE success = false" ); \
	  if [ "$$bad" != "0" ]; then printf '   ✖ %s migration(s) failed\n' "$$bad"; exit 1; fi; \
	else \
	  printf '   ✖ flyway_schema_history is missing — the API never migrated\n'; exit 1; \
	fi
	@printf '\nTables\n'
	@$(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -c "\dt"
	@expected_tables='roles users user_roles cities catalog_translations teams players matches match_goals match_lineups match_lineup_players hotels restaurants transport places'; \
	  actual_tables="$$( $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -tAc \
	    "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename IN ('roles', 'users', 'user_roles', 'cities', 'catalog_translations', 'teams', 'players', 'matches', 'match_goals', 'match_lineups', 'match_lineup_players', 'hotels', 'restaurants', 'transport', 'places')" | tr '\n' ' ' )"; \
	  missing=0; \
	  for table in $$expected_tables; do \
	    case " $$actual_tables " in \
	      *" $$table "*) : ;; \
	      *) printf '   ✖ required table missing: %s\n' "$$table"; missing=1 ;; \
	    esac; \
	  done; \
	  if [ "$$missing" -ne 0 ]; then exit 1; fi; \
	  printf '   ✔ all required tables exist\n'
	@printf '\nSeed data\n'
	@for expected in roles:2 cities:6 teams:17 matches:12 hotels:30 restaurants:30 transport:18 places:24; do \
	  table=$${expected%%:*}; expected_count=$${expected##*:}; \
	  actual_count=$$( $(DC) exec -T db psql -U $(POSTGRES_USER) -d $(POSTGRES_DB) -tAc "SELECT count(*) FROM $$table" ); \
	  if [ "$$actual_count" != "$$expected_count" ]; then \
	    printf '   ✖ %s: expected %s rows, found %s\n' "$$table" "$$expected_count" "$$actual_count"; exit 1; \
	  fi; \
	  printf '   ✔ %s: %s rows\n' "$$table" "$$actual_count"; \
	done
	@printf '\nEndpoints\n'
	@if command -v curl >/dev/null 2>&1; then \
	  code=$$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "http://localhost:$(API_PORT)/actuator/health" 2>/dev/null || echo 000); \
	  if [ "$$code" != "200" ]; then printf '   ✖ backend health returned HTTP %s on :%s\n' "$$code" "$(API_PORT)"; exit 1; fi; \
	  body=$$(curl -s --max-time 10 "http://localhost:$(API_PORT)/actuator/health" 2>/dev/null); \
	  case "$$body" in *'"UP"'*) printf '   ✔ backend  :%s healthy — /actuator/health = UP\n' "$(API_PORT)";; \
	    *) printf '   ✖ backend responded HTTP %s but health is not UP: %s\n' "$$code" "$$body"; exit 1;; esac; \
	  for path in /api/v1/cities /api/v1/matches /api/v1/teams/00000000-0000-4000-8000-700000000001 /api/v1/teams/00000000-0000-4000-8000-700000000001/squad /api/v1/hotels /api/v1/restaurants /api/v1/transport /api/v1/places /v3/api-docs; do \
	    endpoint_code=$$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "http://localhost:$(API_PORT)$$path" 2>/dev/null || echo 000); \
	    if [ "$$endpoint_code" != "200" ]; then \
	      printf '   ✖ %s returned HTTP %s\n' "$$path" "$$endpoint_code"; exit 1; \
	    fi; \
	    printf '   ✔ %s returned HTTP 200\n' "$$path"; \
	  done; \
	  wcode=$$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 "http://localhost:$(WEB_PORT)/" 2>/dev/null || echo 000); \
	  if [ "$$wcode" != "200" ]; then printf '   ✖ frontend returned HTTP %s on :%s\n' "$$wcode" "$(WEB_PORT)"; exit 1; \
	  else printf '   ✔ frontend :%s reachable (HTTP 200)\n' "$(WEB_PORT)"; fi; \
	else \
	  printf '   ✖ curl is required for HTTP verification\n'; exit 1; \
	fi
	@printf '\n✔ Verification finished.\n\n'

# Containers, network and the images built from this repo — never the sources
# and never the database volume.
clean:
	@printf '\n▶ Removing AtlasMatch containers, network and project images...\n'
	@$(DC) down --remove-orphans --rmi local
	@printf '✔ Cleaned. Sources untouched; database volume kept (use `make db-reset`).\n'
	@printf '  Run `make` to bring everything back.\n'
