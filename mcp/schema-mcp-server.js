#!/usr/bin/env node

/**
 * Lightweight MCP server that exposes JSON Stream Faker validation and metadata
 * capabilities via JSON-RPC over stdio.
 */

const BASE_URL = process.env.JSON_STREAM_FAKER_BASE_URL || 'http://localhost:8085';
const PROTOCOL_VERSION = '2024-11-05';

let buffer = Buffer.alloc(0);
let shuttingDown = false;

process.stdin.on('data', chunk => {
  buffer = Buffer.concat([buffer, chunk]);
  processBuffer();
});

process.stdin.on('end', () => {
  process.exit(0);
});

function logDebug(message) {
  if (process.env.MCP_DEBUG) {
    process.stderr.write(`[mcp] ${message}\n`);
  }
}

function processBuffer() {
  while (true) {
    const headerEnd = buffer.indexOf('\r\n\r\n');
    if (headerEnd === -1) {
      return;
    }

    const headerContent = buffer.slice(0, headerEnd).toString('utf8');
    const match = headerContent.match(/Content-Length: (\d+)/i);
    if (!match) {
      buffer = buffer.slice(headerEnd + 4);
      continue;
    }

    const length = parseInt(match[1], 10);
    const totalLength = headerEnd + 4 + length;
    if (buffer.length < totalLength) {
      return;
    }

    const bodyBuffer = buffer.slice(headerEnd + 4, totalLength);
    buffer = buffer.slice(totalLength);

    try {
      const message = JSON.parse(bodyBuffer.toString('utf8'));
      handleMessage(message);
    } catch (err) {
      logDebug(`Failed to parse MCP message: ${err.message}`);
    }
  }
}

function sendResponse(id, result) {
  if (typeof id === 'undefined') {
    return;
  }
  const response = { jsonrpc: '2.0', id, result };
  sendMessage(response);
}

function sendError(id, code, message, data) {
  if (typeof id === 'undefined') {
    return;
  }
  const error = { jsonrpc: '2.0', id, error: { code, message, data } };
  sendMessage(error);
}

function sendMessage(payload) {
  const json = JSON.stringify(payload);
  const header = `Content-Length: ${Buffer.byteLength(json, 'utf8')}\r\n\r\n`;
  process.stdout.write(header + json);
}

async function handleMessage(message) {
  const { id, method, params } = message;
  try {
    switch (method) {
      case 'initialize':
        sendResponse(id, {
          protocolVersion: PROTOCOL_VERSION,
          capabilities: {
            tools: { listChanged: true }
          },
          serverInfo: {
            name: 'json-stream-faker-mcp',
            version: '1.0.0'
          }
        });
        break;
      case 'ping':
        sendResponse(id, {});
        break;
      case 'tools/list':
        sendResponse(id, {
          tools: [buildMetadataTool(), buildValidateTool()]
        });
        break;
      case 'tools/call':
        if (!params || !params.name) {
          throw new Error('Missing tool name');
        }
        if (params.name === 'get_schema_metadata') {
          sendResponse(id, await callMetadataTool());
        } else if (params.name === 'validate_schema') {
          sendResponse(id, await callValidateTool(params.arguments || {}));
        } else {
          throw new Error(`Unknown tool: ${params.name}`);
        }
        break;
      case 'shutdown':
        shuttingDown = true;
        sendResponse(id, null);
        break;
      case 'exit':
        process.exit(shuttingDown ? 0 : 1);
        break;
      default:
        sendError(id, -32601, `Unsupported method: ${method}`);
    }
  } catch (err) {
    sendError(id, -32000, err.message);
  }
}

function buildMetadataTool() {
  return {
    name: 'get_schema_metadata',
    description: 'Return supported schema field types, semantic tags, and extensions.',
    inputSchema: {
      type: 'object',
      properties: {
        refresh: {
          type: 'boolean',
          description: 'Force a fresh fetch instead of using cached response.'
        }
      }
    }
  };
}

function buildValidateTool() {
  return {
    name: 'validate_schema',
    description: 'Validate JSON schema content using the JSON Stream Faker service before registering it.',
    inputSchema: {
      type: 'object',
      required: ['schemaContent'],
      properties: {
        schemaContent: {
          type: 'string',
          description: 'Raw schema JSON as a string.'
        }
      }
    }
  };
}

let cachedMetadata = null;
let lastMetadataFetchedAt = 0;

async function callMetadataTool(args = {}) {
  const { refresh = false } = args;
  const now = Date.now();
  if (!refresh && cachedMetadata && now - lastMetadataFetchedAt < 60000) {
    return { data: cachedMetadata, cached: true };
  }

  const response = await fetch(`${BASE_URL}/api/schemas/metadata`);
  if (!response.ok) {
    throw new Error(`Metadata request failed with HTTP ${response.status}`);
  }
  const body = await response.json();
  cachedMetadata = body;
  lastMetadataFetchedAt = now;
  return { data: body, cached: false };
}

async function callValidateTool(args) {
  const schemaContent = args.schemaContent;
  if (!schemaContent) {
    throw new Error('schemaContent is required');
  }

  const response = await fetch(`${BASE_URL}/api/schemas/validate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ schemaContent })
  });

  const body = await response.json();
  if (!response.ok) {
    throw new Error(`Validation request failed with HTTP ${response.status}: ${JSON.stringify(body)}`);
  }

  return body;
}

logDebug(`Starting MCP server with base URL ${BASE_URL}`);
