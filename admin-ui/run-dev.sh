#!/bin/bash

# Script to run the admin UI locally for development

echo "Starting JSON Stream Faker Admin UI in development mode..."
echo "This will connect to a backend running on http://localhost:8085"

cd "$(dirname "$0")"
npm start