#!/bin/bash

# Export PATH at the very beginning to ensure tools are found
export PATH="/Applications/Docker.app/Contents/Resources/bin:/usr/local/bin:/opt/homebrew/opt/openjdk@17/bin:$PATH"

# Move to script directory to ensure relative paths working
cd "$(dirname "$0")" || exit

# Export Secrets (In production these should come from a secure vault)
export EC_DB_USER=ecochain
export EC_DB_PASSWORD=ecochain123


# Check if Docker Desktop is running
if ! pgrep -x "Docker" > /dev/null; then
    echo "Docker Desktop is not running. Starting it..."
    open -a Docker
    echo "Waiting for Docker to be ready..."
    sleep 10
fi

# Wait for Docker daemon to be ready
until docker info > /dev/null 2>&1; do
    echo "Waiting for Docker daemon..."
    sleep 2
done

echo "Docker is ready!"

# Ensure setup_env has been run (Java check)
if ! command -v java &> /dev/null; then
    echo "Warning: Java not found. Please run ./setup_env.sh first."
fi

echo "Building and starting with Docker (Multi-stage build)..."

# Detect Docker Command
DOCKER_CMD=""
if command -v docker &> /dev/null; then
    DOCKER_CMD="docker"
elif [ -x "/usr/local/bin/docker" ]; then
    DOCKER_CMD="/usr/local/bin/docker"
elif [ -x "/usr/bin/docker" ]; then
    DOCKER_CMD="/usr/bin/docker"
elif [ -x "/Applications/Docker.app/Contents/Resources/bin/docker" ]; then
    DOCKER_CMD="/Applications/Docker.app/Contents/Resources/bin/docker"
fi

if [ -z "$DOCKER_CMD" ]; then
    echo "Error: Docker not found. Please ensure Docker Desktop is installed and running."
    exit 1
fi

echo "Using Docker binary: $DOCKER_CMD"

echo "Stopping existing containers and volumes..."
"$DOCKER_CMD" compose down -v

echo "Removing old images..."
"$DOCKER_CMD" image prune -af --filter label=project=eco-app

echo ""

echo "Starting infrastructure and services with Docker Compose..."
"$DOCKER_CMD" compose up --build -d

if [ $? -ne 0 ]; then
    echo "Docker Compose failed to start!"
    exit 1
fi

echo ""
echo "=================================================="
echo " Application Started Successfully!"
echo "=================================================="
echo "Access the services at:"
echo " - API Gateway:      http://localhost:8080"
echo " - Eureka Discovery: http://localhost:8761"
echo " - Keycloak Auth:    http://localhost:8180"
echo " - Zipkin Tracing:   http://localhost:9411"
# RabbitMQ is now internal only
echo ""
echo "To stop the application, run:"
echo "  ./docker-compose down"
echo "=================================================="
