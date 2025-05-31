#!/bin/bash

# Script to test SSE connection using multiple methods (curl and Browser-like approach)
# This provides more comprehensive testing for identifying connection issues

echo "Advanced SSE Connection Tester for json-stream-faker-v2"
echo "======================================================"

# Default values
HOST="localhost"
PORT="8080"
ENDPOINT="/api/schemas/stream-updates"
METHOD="curl"
TIMEOUT=30

# Parse command line arguments
while [[ "$#" -gt 0 ]]; do
    case $1 in
        -h|--host) HOST="$2"; shift ;;
        -p|--port) PORT="$2"; shift ;;
        -e|--endpoint) ENDPOINT="$2"; shift ;;
        -m|--method) METHOD="$2"; shift ;;
        -t|--timeout) TIMEOUT="$2"; shift ;;
        --help) 
            echo "Usage: $0 [options]"
            echo "Options:"
            echo "  -h, --host HOST      Host address (default: localhost)"
            echo "  -p, --port PORT      Port number (default: 8080)"
            echo "  -e, --endpoint PATH  API endpoint path (default: /api/schemas/stream-updates)"
            echo "  -m, --method METHOD  Testing method: curl, wget, or httpie (default: curl)"
            echo "  -t, --timeout SEC    Connection timeout in seconds (default: 30)"
            echo "  --help               Show this help message"
            exit 0
            ;;
        *) echo "Unknown parameter: $1"; echo "Use --help for usage information"; exit 1 ;;
    esac
    shift
done

URL="http://${HOST}:${PORT}${ENDPOINT}"
echo "Target URL: $URL"
echo "Testing Method: $METHOD"
echo "Timeout: ${TIMEOUT} seconds"
echo ""

# Function to handle SIGINT (Ctrl+C)
cleanup() {
    echo -e "\nTest interrupted. Closing connections..."
    exit 0
}

# Set up trap for clean exit
trap cleanup SIGINT

# Function to test with curl (best for SSE)
test_with_curl() {
    echo "Testing SSE stream with curl..."
    echo "----------------------------------------------"
    
    # Add a timestamp query parameter to prevent caching
    TIMESTAMP=$(date +%s)
    TEST_URL="${URL}?_=${TIMESTAMP}"
    
    # First make a HEAD request to check if the endpoint is reachable
    echo "Checking endpoint availability..."
    HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -I "$TEST_URL")
    
    if [[ "$HTTP_CODE" == "200" || "$HTTP_CODE" == "307" || "$HTTP_CODE" == "308" || "$HTTP_CODE" == "302" || "$HTTP_CODE" == "301" ]]; then
        echo "✓ Endpoint is reachable (HTTP $HTTP_CODE)"
    else
        echo "✗ Endpoint returned HTTP $HTTP_CODE - may not be accessible"
        if [[ "$HTTP_CODE" == "404" ]]; then
            echo "  The endpoint path '$ENDPOINT' might be incorrect"
        elif [[ "$HTTP_CODE" == "401" || "$HTTP_CODE" == "403" ]]; then
            echo "  Authentication might be required"
        fi
    fi
    
    echo ""
    echo "Connecting to SSE stream..."
    echo "Press Ctrl+C to stop"
    echo "----------------------------------------------"
    
    # Connect with proper SSE headers
    curl -N \
        -H "Accept: text/event-stream" \
        -H "Cache-Control: no-cache" \
        -H "Connection: keep-alive" \
        "$TEST_URL" 2>/dev/null | \
    while IFS= read -r line; do
        # Process each line of the SSE stream
        if [[ -z "$line" ]]; then
            echo "──────────────────── EVENT BOUNDARY ────────────────────"
        elif [[ "$line" == :* ]]; then
            # Comment line (often heartbeat)
            echo -e "\033[90m${line}\033[0m"  # Gray color for comments
        elif [[ "$line" == data:* ]]; then
            # Data line (try to format JSON)
            DATA="${line:5}"
            if [[ "$DATA" == \{* ]] || [[ "$DATA" == \[* ]]; then
                echo -e "\033[36mdata:\033[0m"  # Cyan color for data label
                echo "$DATA" | python3 -m json.tool | sed 's/^/  /' || echo "  $DATA"
            else
                echo -e "\033[36m${line}\033[0m"  # Cyan for non-JSON data
            fi
        elif [[ "$line" == event:* ]]; then
            # Event type
            echo -e "\033[33m${line}\033[0m"  # Yellow for event type
        elif [[ "$line" == id:* ]]; then
            # Event ID
            echo -e "\033[35m${line}\033[0m"  # Purple for event ID
        elif [[ "$line" == retry:* ]]; then
            # Retry directive
            echo -e "\033[31m${line}\033[0m"  # Red for retry
        else
            # Other SSE fields
            echo "$line"
        fi
    done
}

# Function to test with HTTPie (more verbose output)
test_with_httpie() {
    if ! command -v http &> /dev/null; then
        echo "HTTPie is not installed. Please install it with: pip install httpie"
        return 1
    fi
    
    echo "Testing SSE stream with HTTPie..."
    echo "----------------------------------------------"
    
    # Use stream mode in HTTPie
    http --stream --timeout=$TIMEOUT GET "$URL" \
        Accept:text/event-stream \
        Cache-Control:no-cache \
        Connection:keep-alive
}

# Function to test with wget (limited SSE support)
test_with_wget() {
    if ! command -v wget &> /dev/null; then
        echo "wget is not installed."
        return 1
    fi
    
    echo "Testing SSE stream with wget..."
    echo "Warning: wget has limited support for streaming responses"
    echo "----------------------------------------------"
    
    # Use wget to fetch the stream
    wget --timeout=$TIMEOUT -qO- \
        --header="Accept: text/event-stream" \
        --header="Cache-Control: no-cache" \
        "$URL"
}

# Run the appropriate test based on the selected method
case $METHOD in
    curl)
        test_with_curl
        ;;
    wget)
        test_with_wget
        ;;
    httpie)
        test_with_httpie
        ;;
    *)
        echo "Unknown method: $METHOD"
        echo "Supported methods: curl, wget, httpie"
        exit 1
        ;;
esac

echo -e "\nTest completed."
