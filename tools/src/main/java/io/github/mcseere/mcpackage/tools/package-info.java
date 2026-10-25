/**
 * The AI tools MCPackage registers with MCAgents, written in pure Java.
 *
 * <p>There is one tool per platform and operation — discovery, version check,
 * dependency resolution and download for each of GitHub, GitLab, Modrinth,
 * Hangar and SpigotMC — named {@code {Prefix}{Work}Tool} and kept in that
 * platform's sub-package ({@code tools.github}, {@code tools.gitlab},
 * {@code tools.modrinth}, {@code tools.hangar}, {@code tools.spigotmc}). The
 * operation bases, the port and the helpers stay here. Every tool implements
 * {@link io.github.mcseere.mcpackage.tools.PluginTool}, a local mirror of
 * MCAgents' {@code AITool} contract, and is handed to MCAgents as a reflective
 * proxy built by {@link io.github.mcseere.mcpackage.tools.MCAgentsToolAdapter}.
 * Nothing here names a Bukkit, Paper, Spigot, Folia or MCAgents type: the server
 * side supplies what the tools need through
 * {@link io.github.mcseere.mcpackage.tools.PackageToolPort}.</p>
 *
 * <p>Every tool checks a {@code mcseere.mcpackage} node before it runs: the
 * server caller always holds it, a player only when online and granted it.
 * Failures — a missing project, a rate limit, a download that is not a jar —
 * come back as an {@code Error:} answer the AI can read, never as an exception.</p>
 */
package io.github.mcseere.mcpackage.tools;
