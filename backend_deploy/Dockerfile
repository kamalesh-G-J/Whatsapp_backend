# Backend deployment image for Render
# Build stage: compile Java sources with bundled MongoDB driver libs
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY backend ./backend
RUN mkdir -p backend/bin \
    && javac -cp "backend/lib/*" -d backend/bin backend/*.java

# Runtime stage: lightweight JRE
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/backend/bin ./bin
COPY backend/lib ./lib
COPY backend/whatsapp_db ./whatsapp_db
ENV JAVA_MAIN=DAY6.WhatsAppHTTPServer
ENV JAVA_OPTS=""
CMD java $JAVA_OPTS -cp "bin:lib/*" $JAVA_MAIN
