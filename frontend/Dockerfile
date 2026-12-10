# ---------------------------------------------------------------------------
# Cyber Heist frontend
#
# Multi-stage build: compile the SPA with Node, then serve the static output
# with nginx. nginx also reverse-proxies /api/ to the backend service, so the
# browser only ever talks to one origin in the Docker deployment (no CORS
# needed there) and VITE_API_BASE_URL stays empty.
# ---------------------------------------------------------------------------

FROM node:24-alpine AS build
WORKDIR /app

# Dependencies first so this layer is cached across source changes.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# Empty by default: apiClient then uses relative URLs and nginx proxies them.
ARG VITE_API_BASE_URL=
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
RUN npm run build

FROM nginx:1.28-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
