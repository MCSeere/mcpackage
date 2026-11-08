/**
 * Asks the configured AI model which file of a release to download.
 *
 * <p>{@link io.github.mcseere.mcpackage.common.ai.FileSelector} is what the
 * install and update runs call; {@link io.github.mcseere.mcpackage.common.ai.OpenRouterFileSelector}
 * sends one chat completions request through the plugin's own
 * {@link io.github.mcseere.mcpackage.common.http.HttpTransport} for any number
 * of packages. Nothing here imports a server type: the platform layer passes
 * the model, the key and the server's name in.</p>
 */
package io.github.mcseere.mcpackage.common.ai;
