# Service Rename: backend → streamfaker-backend

## Overview
The Docker Compose service name has been renamed from `backend` to `streamfaker-backend` to avoid naming conflicts when these services are integrated into other systems.

## Changes Made

### 1. Docker Compose Files
#### `/examples/docker-compose.yml`
- **Service name**: `backend` → `streamfaker-backend`
- **Container name**: `jsf-backend` → `jsf-streamfaker-backend`
- **Dependencies**: Updated `admin-ui` to depend on `streamfaker-backend`

#### `/examples/docker-compose-local-registry.yml`
- **Service name**: `backend` → `streamfaker-backend`
- **Container name**: `jsf-backend` → `jsf-streamfaker-backend`
- **Dependencies**: Updated `admin-ui` to depend on `streamfaker-backend`

### 2. Nginx Configuration
#### `/admin-ui/nginx.conf`
- **SSE endpoint**: `http://backend:8085/api/schemas/stream-updates` → `http://streamfaker-backend:8085/api/schemas/stream-updates`
- **API endpoint**: `http://backend:8085/api/` → `http://streamfaker-backend:8085/api/`

### 3. Documentation
#### `/docs/docker-management.md`
- Updated Docker Compose example to use `streamfaker-backend` service name

## Validation
- ✅ Docker Compose syntax validation passed for both files
- ✅ All service dependencies correctly updated
- ✅ Nginx proxy configuration updated to match new service name
- ✅ Container names updated for consistency

## Migration Notes
If you have existing containers running with the old names:
1. Stop and remove existing containers: `docker-compose down`
2. Start with new configuration: `docker-compose up -d`

## Impact
- **External access**: No change - the service is still accessible on `localhost:8085`
- **Internal networking**: Docker Compose will now use `streamfaker-backend` as the internal hostname
- **Container names**: Containers will have the new `jsf-streamfaker-backend` name for easier identification
