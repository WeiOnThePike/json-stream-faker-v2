# Stage 1: Build the React application
FROM node:16-alpine as build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . ./
RUN npm run build

# Stage 2: Set up nginx to serve the application
FROM nginx:alpine
COPY --from=build /app/build /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
ENV REACT_APP_SSE_URL=""
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]