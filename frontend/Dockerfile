# syntax=docker/dockerfile:1
# ---------- Etapa 1: compilar Angular ----------
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# ---------- Etapa 2: Nginx sirve los estáticos y reenvía /api al backend ----------
FROM nginx:1.29-alpine
# La imagen oficial procesa /etc/nginx/templates/*.template con envsubst al arrancar
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

# BACKEND_URL: URL del API (en compose http://backend:8080; en Render https://<servicio>.onrender.com)
# PORT: Render inyecta su propio puerto; por defecto 80
ENV BACKEND_URL=http://backend:8080 \
    PORT=80
EXPOSE 80
