# Stage 1: Build the SmartCart React + Vite production bundle
FROM node:20-alpine AS builder

WORKDIR /app

# Copy dependency manifests first for optimal Docker layer caching
COPY package.json package-lock.json ./

# Install exact locked dependencies
RUN npm ci

# Copy frontend source files and public assets
COPY . .

# Build optimized static bundle into /app/dist
RUN npm run build

# Stage 2: Serve static build with lightweight Nginx
FROM nginx:alpine

# Remove default Nginx static content
RUN rm -rf /usr/share/nginx/html/*

# Apply custom SPA Nginx configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy compiled Vite build artifacts from builder stage
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
