#!/bin/bash
set -e

# Script to upload a JSON schema file and start generating a data stream
# with the JSON Stream Faker service

# Default values
HOST="localhost"
PORT="8085"
SCHEMA_FILE=""
STREAM_NAME=""
BATCH_SIZE=100  # Default batch size
INTERVAL_MS=1000  # Default interval in milliseconds
OUTPUT="kafka"  # Default output type (kafka, file, console)
OUTPUT_PARAM=""  # Parameter for output (topic name for kafka, file path for file)

# Determine script directory for helper reuse
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

# Parse command line arguments
while [[ $# -gt 0 ]]; do
  key="$1"
  case $key in
    --host)
      HOST="$2"
      shift
      shift
      ;;
    --port)
      PORT="$2"
      shift
      shift
      ;;
    --schema)
      SCHEMA_FILE="$2"
      shift
      shift
      ;;
    --name)
      STREAM_NAME="$2"
      shift
      shift
      ;;
    --batch-size)
      BATCH_SIZE="$2"
      shift
      shift
      ;;
    --interval)
      INTERVAL_MS="$2"
      shift
      shift
      ;;
    --output)
      OUTPUT="$2"
      shift
      shift
      ;;
    --output-param)
      OUTPUT_PARAM="$2"
      shift
      shift
      ;;
    --help|-h)
      echo "Usage: ./create-stream.sh [options]"
      echo ""
      echo "Options:"
      echo "  --host HOST              Specify the host (default: localhost)"
      echo "  --port PORT              Specify the port (default: 8085)"
      echo "  --schema FILE            JSON schema file path (required)"
      echo "  --name NAME              Stream name (required)"
      echo "  --batch-size SIZE        Number of records per batch (default: 100)"
      echo "  --interval MS            Interval between batches in ms (default: 1000)"
      echo "  --output TYPE            Output type: kafka, file, or console (default: kafka)"
      echo "  --output-param PARAM     Topic name for kafka or file path for file output"
      echo "  --help, -h               Show this help message"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

# Validate required parameters
if [ -z "$SCHEMA_FILE" ]; then
  echo "Error: Schema file (--schema) is required"
  echo "Run ./create-stream.sh --help for usage information"
  exit 1
fi

if [ -z "$STREAM_NAME" ]; then
  echo "Error: Stream name (--name) is required"
  echo "Run ./create-stream.sh --help for usage information"
  exit 1
fi

# Check if schema file exists
if [ ! -f "$SCHEMA_FILE" ]; then
  echo "Error: Schema file '$SCHEMA_FILE' not found"
  exit 1
fi

# Validate schema before attempting to upload
VALIDATE_SCRIPT="${SCRIPT_DIR}/validate-schema.sh"
if [ -f "$VALIDATE_SCRIPT" ]; then
  echo "Validating schema before upload..."
  if ! "$VALIDATE_SCRIPT" --schema "$SCHEMA_FILE" --host "$HOST" --port "$PORT" --quiet; then
    echo "Schema validation failed. Fix the schema before creating the stream."
    exit 1
  fi
else
  echo "Warning: ${VALIDATE_SCRIPT} not found. Skipping pre-upload validation."
fi

# Base URL for the service
BASE_URL="http://${HOST}:${PORT}"

echo "===== Creating a new data stream with JSON Stream Faker ====="
echo "Host: $HOST:$PORT"
echo "Schema file: $SCHEMA_FILE"
echo "Stream name: $STREAM_NAME"
echo "Batch size: $BATCH_SIZE"
echo "Interval: $INTERVAL_MS ms"
echo "Output type: $OUTPUT"
if [ -n "$OUTPUT_PARAM" ]; then
  echo "Output parameter: $OUTPUT_PARAM"
fi

# Read the schema file content
SCHEMA_CONTENT=$(cat "$SCHEMA_FILE")
TOPIC_NAME=${OUTPUT_PARAM:-$STREAM_NAME}

# Create the JSON payload according to what the API expects
TMP_PAYLOAD=$(mktemp)
cat > "$TMP_PAYLOAD" << EOF
{
  "schemaContent": $(printf '%s' "$SCHEMA_CONTENT" | jq -s -R .),
  "schemaName": "$STREAM_NAME",
  "kafkaTopic": "$TOPIC_NAME",
  "batchSize": $BATCH_SIZE,
  "intervalMs": $INTERVAL_MS,
  "autoStart": true
}
EOF

# Step 1: Upload the schema to the service
SCHEMA_UPLOAD_ENDPOINT="${BASE_URL}/api/schemas"
echo "Step 1: Uploading schema to: $SCHEMA_UPLOAD_ENDPOINT"
UPLOAD_RESULT=$(curl -s -X POST -H "Content-Type: application/json" -d @"$TMP_PAYLOAD" "$SCHEMA_UPLOAD_ENDPOINT")
echo "Upload result: $UPLOAD_RESULT"

# Extract the schema ID from the upload result
SCHEMA_ID=$(echo "$UPLOAD_RESULT" | grep -o '"id":"[^"]*"' | sed 's/"id":"//;s/"//')

# Clean up temporary file
rm "$TMP_PAYLOAD"

# If no schema ID was found, the upload might have failed
if [ -z "$SCHEMA_ID" ]; then
  echo "Error: Failed to get schema ID from upload response"
  echo "The upload might have failed or the response format was unexpected"
  exit 1
fi

echo "Schema uploaded successfully with ID: $SCHEMA_ID"

# Step 2: Check if autoStart was set to true, if not, start the data generation manually
if [[ "$UPLOAD_RESULT" != *"autoStart"*"true"* ]]; then
  SCHEMA_START_ENDPOINT="${BASE_URL}/api/schemas/${SCHEMA_ID}/start"
  echo "Step 2: Starting data generation at: $SCHEMA_START_ENDPOINT"
  START_RESULT=$(curl -s -X POST "$SCHEMA_START_ENDPOINT")
  echo "Start result: $START_RESULT"
else
  echo "Step 2: Data generation started automatically"
  START_RESULT="Generator started successfully"
fi

# Check result and display information
if [[ "$START_RESULT" == *"started"* || "$UPLOAD_RESULT" == *"autoStart"*"true"* ]]; then
  echo "===== Stream successfully created and started! ====="
  echo ""
  echo "Stream name: $STREAM_NAME"
  echo "Stream ID: $SCHEMA_ID"
  
  # Output instructions based on destination type
  case "$OUTPUT" in
    kafka)
      echo "Data is being sent to Kafka topic: $TOPIC_NAME"
      echo ""
      echo "To view the data in Kafka UI: http://${HOST}:8080"
      echo "Or use the Kafka consumer tool:"
      echo "kafka-console-consumer.sh --bootstrap-server ${HOST}:9092 --topic $TOPIC_NAME --from-beginning"
      ;;
    file)
      FILE=${OUTPUT_PARAM:-"output-${STREAM_NAME}.json"}
      echo "Data is being written to file: $FILE"
      echo ""
      echo "To monitor file growth:"
      echo "tail -f $FILE"
      ;;
    console)
      echo "Data is being written to the console output of the service"
      echo ""
      echo "To view the data, check the service logs"
      ;;
  esac
  
  echo ""
  echo "To check stream health:"
  echo "./check-health.sh"
  echo ""
  echo "To stop the stream:"
  SCHEMA_STOP_ENDPOINT="${BASE_URL}/api/schemas/${SCHEMA_ID}/stop"
  echo "curl -X POST $SCHEMA_STOP_ENDPOINT"
else
  echo "===== Error starting the stream! ====="
  echo "Check if the service is running and the schema is valid"
fi
