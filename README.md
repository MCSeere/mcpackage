# MCSeere (`mcpackage`)

**The Intelligent AI-Powered Package Manager for Minecraft Servers**

`mcpackage` (developed under the MCSeere organization) is a next-generation, AI-driven package manager and updater for Minecraft plugins. Designed for the MCEngine ecosystem, it automates plugin discovery, compatibility checking, and downloading across multiple platforms using Model Context Protocol (MCP) and AI tool calling.

## 🚀 Core Features

*   **AI-Powered Operations**: Integrates with MCAgents to intelligently check server environment compatibility (Paper, Folia, Spigot, Fabric) *before* downloading updates to prevent server crashes.
*   **Multi-Platform Support**: Seamlessly fetches releases and updates from GitHub, GitLab, Modrinth, Hangar (PaperMC), and SpigotMC.
*   **Conversational Administration**: Allows server owners to manage, update, and discover plugins using natural language commands.
*   **Smart Dependency Resolution**: Automatically detects and fetches required dependencies for target plugins.

## 📂 Configuration & State Management

The system separates authentication from state management. 

*   `config.yml`: The core configuration file used to store platform authentication tokens (e.g., GitHub Personal Access Tokens, Modrinth API keys) securely.
*   **State Files (`*.json`)**: The following JSON files act as state/lock files. They **only save the records of downloaded plugins**, tracking the exact version tag, repository slug, and platform origin currently installed on your server.
    *   `github.json` - Tracks plugins downloaded from GitHub Releases.
    *   `gitlab.json` - Tracks plugins downloaded from GitLab Releases.
    *   `modrinth.json` - Tracks plugins downloaded via Modrinth project slugs.
    *   `spigotmc.json` - Tracks plugins downloaded from SpigotMC resources.
    *   `papermc.json` - Tracks plugins downloaded from PaperMC/Hangar.
    *   *(More platform state files will be generated as new platforms like Azure or Bitbucket are integrated).*

## ⚖️ License & Terms of Use

This software is **PROPRIETARY AND COMMERCIAL**. It is not open-source. 
Usage is strictly limited to authorized MCSeere organizations, individuals with explicit written permission, and users holding an active monthly or yearly subscription. Reverse engineering, redistribution, and unauthorized sharing are strictly prohibited. 

Please see the [LICENSE](LICENSE) file for full legal terms and conditions.
