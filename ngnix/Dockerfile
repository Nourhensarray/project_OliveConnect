# Construire le frontend Angular.
FROM node:22-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Servir Angular et transmettre l'API au backend privé.
FROM nginx:alpine
RUN apk add --no-cache gettext && rm -f /etc/nginx/conf.d/default.conf
COPY ngnix/nginx.conf /etc/nginx/nginx.conf.template
COPY --from=frontend-build /app/frontend/dist/frontend/browser /usr/share/nginx/html
EXPOSE 10000
CMD ["sh", "-c", "envsubst '${BACKEND_PRIVATE_URL}' < /etc/nginx/nginx.conf.template > /etc/nginx/nginx.conf && nginx -t && exec nginx -g 'daemon off;'"]
