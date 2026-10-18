# Development image for the Angular dev server (`ng serve`).
#
# Dependencies are installed at image build time, so `make` needs no host Node.js
# and never runs `npm install` on the developer's machine.
# Debian slim (not Alpine) because the Angular build chain ships prebuilt native
# binaries; glibc avoids musl-related surprises across architectures.
FROM node:22-bookworm-slim

WORKDIR /app

# Install dependencies first so this layer is cached until the lockfile changes.
# --no-audit/--no-fund skip two network round-trips per install; the cache mount
# keeps the npm download cache across rebuilds so a lockfile change is fast too.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm \
    npm ci --no-audit --no-fund

ENV NG_CLI_ANALYTICS=false
ENV CI=true

# Source can be bind-mounted at runtime; polling detects host edits across Docker
# filesystem boundaries.
COPY . .

EXPOSE 4200

CMD ["npm", "start", "--", "--host", "0.0.0.0", "--poll", "1000"]
