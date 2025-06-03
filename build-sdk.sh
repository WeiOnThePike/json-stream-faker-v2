#!/bin/bash

# SDK Build and Test Script
# This script builds the JSON Stream Faker SDK and runs tests

set -e

echo "=== JSON Stream Faker SDK Build Script ==="
echo

# Change to the project root directory
cd "$(dirname "$0")"

echo "📦 Building the SDK..."
./gradlew :json-stream-faker-sdk:clean :json-stream-faker-sdk:build

echo
echo "🧪 Running tests..."
./gradlew :json-stream-faker-sdk:test

echo
echo "📊 Test Results:"
if [ -f "json-stream-faker-sdk/build/reports/tests/test/index.html" ]; then
    echo "Test report available at: json-stream-faker-sdk/build/reports/tests/test/index.html"
fi

echo
echo "📦 Built artifacts:"
ls -la json-stream-faker-sdk/build/libs/

echo
echo "✅ SDK build completed successfully!"
echo
echo "To publish to local Maven repository:"
echo "  ./gradlew :json-stream-faker-sdk:publishToMavenLocal"
echo
echo "To publish to GitHub Packages (requires authentication):"
echo "  ./gradlew :json-stream-faker-sdk:publish"
echo
echo "To use the SDK in another project, add this dependency:"
echo "  implementation 'com.github.smartnose:json-stream-faker-sdk:1.0.0'"
