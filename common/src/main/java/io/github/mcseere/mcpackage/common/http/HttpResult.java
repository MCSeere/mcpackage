package io.github.mcseere.mcpackage.common.http;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * One HTTP response, fully read.
 *
 * @param status   The status code.
 * @param headers  The response headers, with lowercase names.
 * @param body     The body bytes.
 * @param finalUri The URI that answered, after redirects.
 */
public record HttpResult(int status, Map<String, List<String>> headers, byte[] body, URI finalUri) {

    /**
     * Normalizes the fields so none is null.
     */
    public HttpResult {
        headers = (headers == null) ? Map.of() : headers;
        body = (body == null) ? new byte[0] : body;
    }

    /**
     * Reports whether the status is 2xx.
     *
     * @return True on success.
     */
    public boolean isSuccess() {
        return this.status >= 200 && this.status < 300;
    }

    /**
     * Decodes the body as UTF-8 text.
     *
     * @return The body text.
     */
    public String text() {
        return new String(this.body, StandardCharsets.UTF_8);
    }

    /**
     * Reads the first value of a header.
     *
     * @param name The header name, in any case.
     * @return The value, or empty when absent.
     */
    public Optional<String> header(String name) {
        List<String> values = this.headers.get(name.toLowerCase(Locale.ROOT));
        return (values == null || values.isEmpty()) ? Optional.empty() : Optional.ofNullable(values.get(0));
    }
}
