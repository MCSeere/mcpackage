/**
 * The client side of the central server ({@code MCEngine/server-expressjs}).
 *
 * <p>Used when {@code database.type} is {@code central}:
 * {@link io.github.mcseere.mcpackage.common.central.CentralPackageStates} keeps the installed
 * package records under the server's {@code /api/mcpackage} routes, keyed by this game server's
 * {@link io.github.mcseere.mcpackage.common.central.ServerId}. Pure Java, like the rest of
 * {@code common}.</p>
 */
package io.github.mcseere.mcpackage.common.central;
