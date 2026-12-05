package com.example.mandi.service;

import com.example.mandi.model.PriceRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for AgmarknetService multi-state support.
 * Verifies that the API URL contains the correct state and commodity,
 * and that the cache file name includes the state.
 */
@SpringBootTest
class AgmarknetServiceStateTest {

    @Autowired
    private AgmarknetService agmarknetService;

    @MockBean
    private RestClient restClient;

    @TempDir
    Path tempDir;

    @Test
    void fetchPricesUsesCorrectStateAndCommodityInUrl() throws Exception {
        // Arrange: set temp cache dir via reflection
        java.lang.reflect.Field cacheDirField = AgmarknetService.class.getDeclaredField("cacheDir");
        cacheDirField.setAccessible(true);
        cacheDirField.set(agmarknetService, tempDir);

        // Mock RestClient chain: get() -> RequestHeadersUriSpec -> uri() -> RequestBodySpec -> retrieve() -> ResponseSpec
        RestClient.RequestHeadersUriSpec headersUriSpec = mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.RequestBodySpec requestBodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.get()).thenReturn(headersUriSpec);

        // Mock UriBuilder to capture queryParam calls
        UriBuilder mockUriBuilder = mock(UriBuilder.class);
        when(mockUriBuilder.queryParam(anyString(), any(Object.class))).thenReturn(mockUriBuilder);
        when(mockUriBuilder.build()).thenReturn(URI.create("http://example.com"));

        // Capture the URI-building function and apply it to our mock UriBuilder
        when(headersUriSpec.uri(any(Function.class))).thenAnswer(invocation -> {
            Function<UriBuilder, URI> func = invocation.getArgument(0);
            func.apply(mockUriBuilder);
            return requestBodySpec;
        });

        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(Map.class)).thenReturn(Map.of("records", List.of()));

        // Act: call fetchPrices with Gujarat and Onion
        agmarknetService.fetchPrices("Onion", "Gujarat");

        // Assert: UriBuilder was called with correct state and commodity
        verify(mockUriBuilder, atLeastOnce()).queryParam("filters[state]", "Gujarat");
        verify(mockUriBuilder, atLeastOnce()).queryParam("filters[commodity]", "Onion");
    }

    @Test
    void cacheFileNameIncludesState() throws Exception {
        // Use reflection to call the private cacheFile method
        java.lang.reflect.Method method = AgmarknetService.class.getDeclaredMethod("cacheFile", String.class, String.class);
        method.setAccessible(true);

        Path gujaratOnionCache = (Path) method.invoke(agmarknetService, "Onion", "Gujarat");
        Path maharashtraOnionCache = (Path) method.invoke(agmarknetService, "Onion", "Maharashtra");
        Path gujaratPotatoCache = (Path) method.invoke(agmarknetService, "Potato", "Gujarat");

        assertThat(gujaratOnionCache.getFileName().toString()).isEqualTo("Gujarat_Onion.json");
        assertThat(maharashtraOnionCache.getFileName().toString()).isEqualTo("Maharashtra_Onion.json");
        assertThat(gujaratPotatoCache.getFileName().toString()).isEqualTo("Gujarat_Potato.json");
        assertThat(gujaratOnionCache).isNotEqualTo(maharashtraOnionCache);
        assertThat(gujaratOnionCache).isNotEqualTo(gujaratPotatoCache);
    }
}
