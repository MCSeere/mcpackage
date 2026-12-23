package io.github.mcseere.mcpackage.common.provider;

import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.ProviderSettings;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A provider that reads its platform's own HTTP API: the settings, the token
 * header and the requests.
 */
public abstract class AbstractHttpProvider extends AbstractProvider {

    /**
     * The base URL and token.
     */
    private final ProviderSettings settings;

    /**
     * Sends the requests, with this provider's headers.
     */
    private final ProviderRequests http;

    /**
     * Builds the provider.
     *
     * @param platform  The platform served.
     * @param transport Sends the requests.
     * @param settings  The base URL and token.
     * @param userAgent The {@code User-Agent} sent with every request.
     */
    protected AbstractHttpProvider(PlatformType platform, HttpTransport transport, ProviderSettings settings, String userAgent) {
        super(platform);
        this.settings = (settings == null) ? ProviderSettings.defaults(platform) : settings;
        this.http = new ProviderRequests(name(), new RestClient(transport, this.settings.baseUrl(), userAgent, () -> {
            Map<String, String> headers = new LinkedHashMap<>();
            authenticate(headers);
            return headers;
        }));
    }

    /**
     * Gets the configured settings.
     *
     * @return The base URL and token.
     */
    protected final ProviderSettings settings() {
        return this.settings;
    }

    /**
     * Gets the request side: the base URL, the headers, status handling and JSON.
     *
     * @return The requests.
     */
    protected final ProviderRequests http() {
        return this.http;
    }

    /**
     * Adds the platform's authentication headers, when a token is configured.
     *
     * @param headers The headers to add to.
     */
    protected void authenticate(Map<String, String> headers) {
        // Most platforms read anonymously; a subclass adds its token header.
    }
}
