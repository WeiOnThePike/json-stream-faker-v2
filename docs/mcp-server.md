# MCP Server for JSON Stream Faker

This repository ships a lightweight [Model Context Protocol](https://modelcontextprotocol.io/) (MCP) server so agentic tools or LLM copilots can ask the JSON Stream Faker service for schema guidance and validation feedback without manually hitting REST APIs.

## Features

The server exposes two tools:

1. **`get_schema_metadata`** – Retrieves the `/api/schemas/metadata` payload so AI agents know every admissible JSON field type, semantic tag, and generator extension. Results are cached for 60 seconds and can be refreshed on demand.
2. **`validate_schema`** – Sends raw schema JSON to `/api/schemas/validate` for fail-fast checks prior to registering a schema.

Both tools share the same base URL and reuse the runtime validation logic in the backend.

## Requirements

- Node.js 18+ (for built-in `fetch`)
- A running JSON Stream Faker service (default `http://localhost:8085`)

## Running the Server

```bash
# Optionally point at a remote deployment
export JSON_STREAM_FAKER_BASE_URL="http://localhost:8085"

# Enable verbose stderr logging
export MCP_DEBUG=1

node mcp/schema-mcp-server.js
```

The server speaks MCP over stdio, so any MCP-compatible client (Claude Desktop, Cursor, custom tooling, etc.) can spawn it as a subprocess. Use the `JSON_STREAM_FAKER_BASE_URL` environment variable to change the backend target.

### Manual Smoke Test

You can send JSON-RPC payloads with `node` to verify wiring:

```bash
node - <<'NODE'
const { spawn } = require('child_process');
const child = spawn('node', ['mcp/schema-mcp-server.js']);
child.stdout.on('data', chunk => process.stdout.write(chunk));
const request = JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'tools/list' });
child.stdin.write(`Content-Length: ${Buffer.byteLength(request)}\r\n\r\n${request}`);
setTimeout(() => child.stdin.end(), 200);
NODE
```

## Tool Definitions

| Tool | Arguments | Description |
| --- | --- | --- |
| `get_schema_metadata` | `refresh` (optional boolean) | Returns supported field types, semantic tags, and generator defaults. |
| `validate_schema` | `schemaContent` (required string) | Validates raw schema content and returns the backend summary/errors. |

All argument schemas follow JSON Schema. You can inspect them through the MCP `tools/list` response.

## Integration Tips

- The server caches metadata responses for performance. Agents that need the freshest snapshot can pass `{ "refresh": true }` to `get_schema_metadata`.
- Validation mirrors the HTTP endpoint, so failures return the same structure that Admin UI and CLI workflows receive.
- Set `MCP_DEBUG=1` to print stderr traces if the MCP client has trouble connecting.
