#!/bin/bash
set -e

# Script to check the health status of the JSON Stream Faker service
# running in a local Docker Compose environment

# Set default values
HOST="localhost"
PORT="8085"
HEALTH_ENDPOINT="/actuator/health"
FORMAT="pretty"  # Options: pretty, json
WATCH=false
INTERVAL=5  # Seconds between checks when in watch mode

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
    --endpoint)
      HEALTH_ENDPOINT="$2"
      shift
      shift
      ;;
    --json)
      FORMAT="json"
      shift
      ;;
    --watch|-w)
      WATCH=true
      shift
      ;;
    --interval)
      INTERVAL="$2"
      shift
      shift
      ;;
    --help|-h)
      echo "Usage: ./check-health.sh [options]"
      echo ""
      echo "Options:"
      echo "  --host HOST       Specify the host (default: localhost)"
      echo "  --port PORT       Specify the port (default: 8085)"
      echo "  --endpoint PATH   Specify the health endpoint path (default: /actuator/health)"
      echo "  --json            Output raw JSON instead of formatted output"
      echo "  --watch, -w       Continuously check health status"
      echo "  --interval SEC    Seconds between health checks in watch mode (default: 5)"
      echo "  --help, -h        Show this help message"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

# Function to check health
check_health() {
  # Build the URL
  URL="http://${HOST}:${PORT}${HEALTH_ENDPOINT}"
  
  echo "Checking health at: ${URL}"
  
  # Make the request with curl
  if [ "$FORMAT" == "json" ]; then
    # Output raw JSON
    curl -s "${URL}"
  else
    # Format the output with jq if available, otherwise just use curl
    if command -v jq &> /dev/null; then
      curl -s "${URL}" | jq '.'
      
      # Extract and display status
      STATUS=$(curl -s "${URL}" | jq -r '.status')
      TOTAL_SCHEMAS=$(curl -s "${URL}" | jq -r '.components.jsonStreamFaker.details.totalSchemas // "N/A"')
      ACTIVE_SCHEMAS=$(curl -s "${URL}" | jq -r '.components.jsonStreamFaker.details.activeSchemas // "N/A"')
      TOTAL_MESSAGES=$(curl -s "${URL}" | jq -r '.components.jsonStreamFaker.details.totalMessages // "N/A"')
      
      echo ""
      echo "Status: ${STATUS}"
      echo "Total Schemas: ${TOTAL_SCHEMAS}"
      echo "Active Schemas: ${ACTIVE_SCHEMAS}"
      echo "Total Messages: ${TOTAL_MESSAGES}"
    else
      echo "jq not found. Installing jq would give you better formatted output."
      curl -s "${URL}"
    fi
  fi
}

# Main execution
if [ "$WATCH" = true ]; then
  # Continuous monitoring
  echo "Watching health status every ${INTERVAL} seconds. Press Ctrl+C to stop."
  while true; do
    check_health
    echo ""
    echo "Last checked: $(date)"
    echo "------------------------"
    sleep "${INTERVAL}"
  done
else
  # Single check
  check_health
fi