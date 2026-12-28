# Build stage
FROM node:24-bookworm-slim AS build

WORKDIR /app

COPY package.json package-lock.json ./

RUN npm ci --include=dev --include=optional

COPY . .

ARG VITE_ALLOW_TEST_LOGIN=false

ENV VITE_ALLOW_TEST_LOGIN=$VITE_ALLOW_TEST_LOGIN

RUN npm run build

# Runtime stage
FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf

COPY --from=build /app/dist/ /usr/share/nginx/html/

EXPOSE 80