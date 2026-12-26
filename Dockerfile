FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /src
COPY pom.xml .
COPY campus-book-common/ campus-book-common/
COPY campus-book-model/ campus-book-model/
COPY campus-book-mapper/ campus-book-mapper/
COPY campus-book-service/ campus-book-service/
COPY campus-book-api/ campus-book-api/
RUN mvn -B -ntp package

FROM eclipse-temurin:21-jre AS api
WORKDIR /app
COPY --from=backend /src/campus-book-api/target/campus-book-api-*.jar /app/app.jar
RUN mkdir upload && chown 10001:10001 upload
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]

FROM node:22-alpine AS frontend
WORKDIR /src
COPY campus-book-ui/package*.json ./
RUN npm ci --no-audit --no-fund
COPY campus-book-ui/ ./
RUN npm run build

FROM nginx:alpine AS web
COPY --from=frontend /src/dist/ /usr/share/nginx/html/
COPY deploy/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
