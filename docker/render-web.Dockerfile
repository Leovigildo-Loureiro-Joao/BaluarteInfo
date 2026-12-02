FROM node:22-alpine AS frontend-build

WORKDIR /app/baluarte
COPY baluarte/package.json baluarte/package-lock.json ./
RUN npm ci
COPY baluarte/ ./

ARG VITE_API_URL=/api
ENV VITE_API_URL=${VITE_API_URL}
RUN npm run build

FROM nginx:alpine

COPY docker/render-web.conf.template /etc/nginx/templates/default.conf.template
COPY docker/runtime-config.js.template /opt/runtime-config.js.template
COPY docker/render-web-entrypoint.sh /docker-entrypoint.d/40-runtime-config.sh
COPY --from=frontend-build /app/baluarte/dist /usr/share/nginx/html

RUN chmod +x /docker-entrypoint.d/40-runtime-config.sh

ENV NGINX_ENVSUBST_FILTER="^(PORT|API_UPSTREAM)$"
ENV PORT=10000
ENV API_UPSTREAM=https://baluarte-api.onrender.com
ENV VITE_GOOGLE_CLIENT_ID=""

EXPOSE 10000
