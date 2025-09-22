# GitHub Proxy

A Scala 3 application that acts as a proxy for Git operations, allowing clients to use their GitHub credentials while the proxy uses a GitHub App for actual repository access.

## Features

- HTTPS Git proxy server
- Client authentication via GitHub personal access tokens
- GitHub App authentication for repository access
- Request logging and audit trail

## Setup

### 1. Create GitHub App

1. Go to GitHub Settings > Developer settings > GitHub Apps
2. Create a new GitHub App with these permissions:
   - Repository permissions: Contents (Read & Write), Metadata (Read)
3. Generate a private key
4. Install the app on target repositories
5. Note the App ID and Installation ID

### 2. Environment Variables

```bash
export GITHUB_APP_ID="your-app-id"
export GITHUB_APP_PRIVATE_KEY="-----BEGIN RSA PRIVATE KEY-----\n...\n-----END RSA PRIVATE KEY-----"
export GITHUB_APP_INSTALLATION_ID="your-installation-id"
```

### 3. Run

```bash
sbt run
```

## Usage

Configure git remote to use the proxy:

```bash
git remote add origin https://your-proxy-server:8080/owner/repo.git
git push origin main
```

Include your GitHub personal access token in the Authorization header or use git credential helper.

## Architecture

- **HttpProxyServer**: Handles HTTPS git requests
- **ClientAuth**: Verifies user GitHub tokens
- **GitHubAuth**: Manages GitHub App authentication
- **Main**: Application entry point