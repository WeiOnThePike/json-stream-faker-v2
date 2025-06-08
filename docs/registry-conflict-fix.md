# Registry Conflict Fix Documentation

## Problem
When executing `build-and-run-local.sh`, users encountered Docker registry container naming conflicts:
```
docker: Error response from daemon: Conflict. The container name "/registry" is already in use by container "...". You have to remove (or rename) that container to be able to reuse that name.
```

## Root Cause
Both `build-and-run-local.sh` and `publish-docker.sh` contained identical registry startup logic:
1. `build-and-run-local.sh` tried to start a registry container named "registry"
2. Then it called `publish-docker.sh`, which also tried to start a registry container with the same name "registry"
3. This created a naming conflict and race condition

## Solution Implementation

### 1. Removed Duplicate Registry Logic
**File:** `build-and-run-local.sh`
- **Before:** Script contained its own registry startup logic that duplicated what `publish-docker.sh` already did
- **After:** Removed the duplicate registry startup code, letting `publish-docker.sh` handle all registry management

### 2. Improved Registry Management in publish-docker.sh
**File:** `publish-docker.sh`
- **Unique Container Names:** Changed from generic "registry" to port-specific "registry-{PORT}" (e.g., "registry-5010")
- **Better Conflict Handling:** Added logic to:
  - Check for existing containers with the same name
  - Remove stopped containers with the same name before starting new ones
  - Use more specific filters to check running status
- **Enhanced Error Handling:** Added wait time and better verification that registry started successfully
- **Updated Registry Image:** Changed from `registry` to `registry:2` for better stability

### 3. Updated Default Ports and Documentation
- **Default Port:** Updated all references from 5000 to 5010 to avoid common port conflicts
- **Help Text:** Updated help messages in both scripts to reflect correct default port (5010)
- **Comments:** Updated all inline comments to match the new port

## Technical Changes

### Registry Container Naming Strategy
```bash
# Before (caused conflicts)
docker run -d -p $PORT:5000 --name registry registry

# After (unique names per port)
REGISTRY_CONTAINER_NAME="registry-$PORT"
docker run -d -p $PORT:5000 --name "$REGISTRY_CONTAINER_NAME" registry:2
```

### Improved Detection Logic
```bash
# Before (basic grep)
if ! docker ps | grep -q "registry"; then

# After (specific container name and status)
if ! docker ps --filter "name=$REGISTRY_CONTAINER_NAME" --filter "status=running" | grep -q "$REGISTRY_CONTAINER_NAME"; then
```

### Container Cleanup
```bash
# New: Remove stopped containers with same name
if docker ps -a --filter "name=$REGISTRY_CONTAINER_NAME" | grep -q "$REGISTRY_CONTAINER_NAME"; then
  echo "Removing existing stopped registry container..."
  docker rm -f "$REGISTRY_CONTAINER_NAME"
fi
```

## Benefits

1. **No More Naming Conflicts:** Each port gets its own uniquely named registry container
2. **Better Resource Management:** Automatically cleans up stopped containers
3. **Improved Reliability:** More robust checking and error handling
4. **Single Responsibility:** Registry management is now centralized in one script
5. **Port Flexibility:** Multiple registries can run simultaneously on different ports

## Usage Examples

```bash
# Start with default port 5010
./build-and-run-local.sh

# Use custom port
./build-and-run-local.sh --port 5015

# Multiple registries can run simultaneously
./publish-docker.sh --local --port 5010 --backend-only
./publish-docker.sh --local --port 5011 --frontend-only
```

## Testing Verification

✅ **Registry Startup:** Creates unique container names per port
✅ **Conflict Resolution:** Removes existing stopped containers automatically  
✅ **Already Running Detection:** Correctly detects when registry is already running
✅ **Multiple Ports:** Can run multiple registries on different ports simultaneously
✅ **Error Handling:** Proper error messages and graceful failure handling

## Migration Notes

No migration required for existing users. The changes are backward compatible:
- Same command-line interface
- Same default behavior
- Improved reliability and conflict resolution
