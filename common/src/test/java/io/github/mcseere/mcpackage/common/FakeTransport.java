package io.github.mcseere.mcpackage.common;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * An offline {@link HttpTransport}: each request is answered by the first rule
 * whose text the {@code Accept} header, a space and the URI contain, and a request no rule matches gets a 404.
 */
public final class FakeTransport implements HttpTransport {

    /**
     * The answers, by URI substring, in the order added.
     */
    private final Map<String, HttpResult> rules = new LinkedHashMap<>();

    /**
     * Every request sent, in order.
     */
    public final List<HttpCall> calls = new CopyOnWriteArrayList<>();

    /**
     * Answers matching requests with a 200 and a text body.
     *
     * @param uriPart Text the URI must contain.
     * @param body    The body.
     * @return This transport.
     */
    public FakeTransport text(String uriPart, String body) {
        return bytes(uriPart, body.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Answers matching requests with a 200 and a byte body.
     *
     * @param uriPart Text the URI must contain.
     * @param body    The body.
     * @return This transport.
     */
    public FakeTransport bytes(String uriPart, byte[] body) {
        return answer(uriPart, 200, Map.of(), body);
    }

    /**
     * Answers matching requests with any status, headers and body.
     *
     * @param uriPart Text the URI must contain.
     * @param status  The status.
     * @param headers The headers, lowercase names.
     * @param body    The body.
     * @return This transport.
     */
    public FakeTransport answer(String uriPart, int status, Map<String, List<String>> headers, byte[] body) {
        this.rules.put(uriPart, new HttpResult(status, headers, body, null));
        return this;
    }

    @Override
    public CompletableFuture<HttpResult> send(HttpCall call) {
        this.calls.add(call);
        String uri = call.headers().getOrDefault("Accept", "") + " " + call.uri();
        for (Map.Entry<String, HttpResult> rule : this.rules.entrySet()) {
            if (uri.contains(rule.getKey())) {
                HttpResult r = rule.getValue();
                return CompletableFuture.completedFuture(new HttpResult(r.status(), r.headers(), r.body(), call.uri()));
            }
        }
        return CompletableFuture.completedFuture(new HttpResult(404, Map.of(), new byte[0], call.uri()));
    }

    /**
     * Finds the first request whose URI contains some text.
     *
     * @param uriPart The text.
     * @return The request.
     */
    public HttpCall call(String uriPart) {
        return this.calls.stream().filter(c -> c.uri().toString().contains(uriPart)).findFirst()
                .orElseThrow(() -> new AssertionError("No request to " + uriPart + " in " + uris()));
    }

    /**
     * Lists the request URIs, for failure messages.
     *
     * @return The URIs.
     */
    public List<URI> uris() {
        return this.calls.stream().map(HttpCall::uri).toList();
    }

    /**
     * Builds a jar holding one {@code plugin.yml}.
     *
     * @param pluginYml The descriptor text.
     * @return The jar's bytes.
     */
    public static byte[] jar(String pluginYml) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("plugin.yml"));
            zip.write(pluginYml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.finish();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
