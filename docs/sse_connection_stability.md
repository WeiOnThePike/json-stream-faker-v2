# SSE Connection Stability Improvements

This document explains the improvements made to the Server-Sent Events (SSE) implementation in json-stream-faker-v2 to address connection timeout issues and sporadic updates.

## Problem Summary

The original implementation had several issues:

1. **Connection Timeouts**: SSE connections frequently timed out due to inadequate timeout settings on both client and server sides.
2. **Inconsistent Heartbeats**: The heartbeat mechanism was not robust enough to keep connections alive across all network conditions.
3. **Poor Reconnection Handling**: When connections failed, reconnection attempts were not always successful.
4. **Lack of Fallback Strategy**: When SSE connections couldn't be established, there was no reliable fallback mechanism.

## Solution Components

Our comprehensive solution addresses these issues at multiple levels:

### Backend (Spring Boot) Improvements

1. **WebMvcConfigurer**: Added a custom WebConfig class to configure async support specifically for SSE:
   - Set default async request timeout to 5 minutes
   - Configured proper CORS settings for SSE connections
   - Disabled caching for SSE endpoints

2. **Enhanced SseEmitter Implementation**:
   - Increased timeout to 5 minutes (from 2 minutes)
   - Implemented more reliable heartbeat mechanism (every 5 seconds)
   - Added better error detection and connection state management
   - Improved thread management and resource cleanup
   - Added unique IDs with timestamps for better event tracking

3. **Application Configuration**:
   - Added specific SSE configuration profile (`application-sse.yml`)
   - Configured Tomcat server parameters for long-lived connections
   - Optimized thread pool settings for SSE connections

### Frontend (React) Improvements

1. **Advanced EventSource Management**:
   - Connection state monitoring
   - Automatic detection of stalled connections (even when browser thinks connection is open)
   - Cache busting for all SSE connections
   - Multi-level timeouts with progressive backoff

2. **Comprehensive Fallback Strategy**:
   - REST API polling fallback when SSE fails
   - Periodic attempts to re-establish SSE even after falling back
   - Smart transition between SSE and polling modes

3. **Resource Cleanup**:
   - Proper timer management
   - Memory leak prevention
   - Graceful connection closing

### Network Configuration

1. **NGINX Configuration**:
   - Dedicated location block for SSE endpoints
   - Disabled buffering for SSE streams
   - Extended timeouts for SSE connections
   - Proper header configuration for SSE

2. **Connection Testing**:
   - Created comprehensive test scripts
   - Added heartbeat monitoring
   - Implemented connection health verification

## How to Use These Improvements

1. **Run with SSE Profile**: 
   ```bash
   ./run-with-sse-profile.sh
   ```
   This runs the application with all the SSE optimizations enabled.

2. **Test SSE Connections**:
   ```bash
   ./test-sse-comprehensive.sh
   ```
   This will test the SSE connection stability and report on message flow.

3. **Monitor Performance**:
   The enhanced implementation includes better logging to help monitor SSE connection health.

## Technical Details

### Spring Boot SSE Configuration

The SSE emitter is configured with:
- 5-minute timeout
- Regular heartbeats (every 5 seconds)
- Proper thread management
- Enhanced error handling

### Frontend SSE Client

The React SSE client includes:
- Connection monitoring
- Heartbeat detection
- Automatic reconnection with exponential backoff
- REST API fallback
- Resource cleanup

### NGINX Configuration

The NGINX proxy is configured with:
- SSE-specific location block
- Disabled buffering
- Extended timeouts
- Connection upgrade handling

## Troubleshooting

If you still experience SSE connection issues:

1. Check server logs for any timeout or connection errors
2. Run `./test-sse-comprehensive.sh` to test connection stability
3. Check client-side console for EventSource errors
4. Verify network configuration doesn't block persistent connections
5. Ensure firewall settings allow long-lived connections

## References

- [Spring SseEmitter Documentation](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/SseEmitter.html)
- [MDN EventSource API](https://developer.mozilla.org/en-US/docs/Web/API/EventSource)
- [NGINX SSE Configuration](https://www.nginx.com/resources/wiki/start/topics/examples/x-accel/#x-accel-buffering)
