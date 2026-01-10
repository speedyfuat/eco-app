#!/bin/bash

# setup_env.sh
# Installs missing dependencies for the EcoChain project.
# Dependencies: Homebrew, OpenJDK 17, Maven, Docker

set -e

echo "Starting environment setup..."

# 1. Check/Install Homebrew
if ! command -v brew &> /dev/null; then
    echo "Homebrew not found. Installing Homebrew..."
    /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
    
    # Add brew to path for the current session (Mac specific for Apple Silicon/Intel)
    if [[ -f /opt/homebrew/bin/brew ]]; then
        eval "$(/opt/homebrew/bin/brew shellenv)"
    elif [[ -f /usr/local/bin/brew ]]; then
        eval "$(/usr/local/bin/brew shellenv)"
    fi
else
    echo "Homebrew is already installed."
fi

# Update brew
echo "Updating Homebrew..."
brew update

# 2. Install OpenJDK 17
if ! command -v java &> /dev/null; then
    echo "Java not found. Installing OpenJDK 17..."
    brew install openjdk@17
    
    # Link java to system path
    sudo ln -sfn /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-17.jdk
    
    echo 'export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"' >> ~/.zshrc
    export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"
else
    echo "Java is already installed: $(java -version 2>&1 | head -n 1)"
fi

# 3. Install Maven
if ! command -v mvn &> /dev/null; then
    echo "Maven not found. Installing Maven..."
    brew install maven
else
    echo "Maven is already installed: $(mvn -version | head -n 1)"
fi

# 4. Install Docker (Cask)
if ! command -v docker &> /dev/null; then
    echo "Docker not found. Installing Docker Desktop..."
    brew install --cask docker || echo "Docker installation failed or requires manual intervention."
    echo "Please open Docker Desktop from your Applications folder to finish setup."
else
    echo "Docker is already installed."
fi

echo "--------------------------------------------------------"
echo "Setup complete!"
echo "Please restart your terminal or run 'source ~/.zshrc' to update paths."
echo "Ensure Docker Desktop is running before starting the project."
