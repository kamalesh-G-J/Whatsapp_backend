# Backend Deploy (Render)

This folder contains the Dockerfile and blueprint to deploy the Java backend to Render.

## Environment variables
- `MONGO_URI` (required) – MongoDB connection string, e.g. `mongodb+srv://kamalesh_gj_Node-js:kamal123@bms.x6ytbhn.mongodb.net/?appName=BMS`
- `MONGO_DB` (optional) – Database name, defaults to `whatsapp_db`
- `JAVA_OPTS` (optional) – Extra JVM flags

> Do not hardcode secrets in the repo. Set them in Render dashboard.

## Deploy with Render Blueprint
1. Commit/push the repo.
2. In Render, choose **Blueprint** and point to `backend_deploy/render.yaml`.
3. Set env vars above for both services (HTTP + WebSocket).
4. Deploy. Health check: `/api/health` on the HTTP service.

## Build locally (optional)
```bash
# from repo root
DOCKER_BUILDKIT=1 docker build -f backend_deploy/Dockerfile -t chat-backend .
```
