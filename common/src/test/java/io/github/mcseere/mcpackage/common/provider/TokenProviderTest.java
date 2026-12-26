package io.github.mcseere.mcpackage.common.provider;

import io.github.mcseere.mcpackage.api.IPlatformProvider;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.common.FakeTransport;
import io.github.mcseere.mcpackage.common.http.HttpErrors;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenProviderTest {

    private final FakeTransport http = new FakeTransport()
            .text("/search", "{\"hits\": []}")
            .text("/project/own/version", "[]")
            .text("/project/other/version", "[]");

    private IPlatformProvider modrinth(PlatformTokenSource tokens) {
        return ProviderRegistry.create(this.http, Map.of(PlatformType.MODRINTH, PlatformType.MODRINTH.defaultBaseUrl()), tokens, "test")
                .get(PlatformType.MODRINTH).orElseThrow();
    }

    private String sentTo(String uriPart) {
        return this.http.call(uriPart).headers().get("Authorization");
    }

    @Test
    void eachRequestSendsTheTokenOfItsProject() {
        IPlatformProvider modrinth = modrinth((platform, project) ->
                platform.id() + (project.isEmpty() ? "-global" : project.equals("own") ? "-own" : ""));
        modrinth.search("econ", 5).join();
        assertThrows(CompletionException.class, () -> modrinth.latestVersion("own").join());
        assertEquals("modrinth-global", sentTo("/search"));
        assertEquals("modrinth-own", sentTo("/project/own/version"));
    }

    @Test
    void sendsNothingWithoutAToken() {
        modrinth(PlatformTokenSource.NONE).search("econ", 5).join();
        assertNull(sentTo("/search"));
    }

    @Test
    void aTokenThatCannotBeReadStopsTheRequest() {
        IPlatformProvider modrinth = modrinth((platform, project) -> {
            throw new IllegalStateException("The database is away");
        });
        Throwable error = HttpErrors.unwrap(assertThrows(CompletionException.class, () -> modrinth.search("econ", 5).join()));
        assertInstanceOf(ProviderException.class, error);
        assertEquals(0, this.http.calls.size());
    }
}
