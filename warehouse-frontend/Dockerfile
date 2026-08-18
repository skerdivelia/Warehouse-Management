# Build stage: Node is needed to compile the app, not to serve it.
FROM node:22-alpine AS build
WORKDIR /build

# npm ci works from the lockfile and is cached until the lockfile changes.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration production

# Runtime stage: nginx serving static files, ~20x smaller than the build image.
FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf

# Angular 17+ emits the browser bundle into dist/<project>/browser.
COPY --from=build /build/dist/warehouse-frontend/browser /usr/share/nginx/html

EXPOSE 80
