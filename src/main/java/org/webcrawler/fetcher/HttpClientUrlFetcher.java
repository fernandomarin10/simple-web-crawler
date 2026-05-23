package org.webcrawler.fetcher;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpClientUrlFetcher implements UrlFetcher {

    private final Duration requestTimeout;
    private final HttpClient client;

    public HttpClientUrlFetcher(HttpClient client, Duration requestTimeout) {
        this.client = client;
        this.requestTimeout = requestTimeout;
    }

    @Override
    public FetchResult fetch(URI uri) throws FetchException {

        HttpRequest request = HttpRequest.newBuilder(uri)
                .GET()
                .timeout(requestTimeout)
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new FetchResult(uri, response.statusCode(), response.body(), getContentType(response));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FetchException(uri, e);
        } catch (IOException e) {
            throw new FetchException(uri, e);
        }
    }

    private String getContentType(HttpResponse<String> response) {
        return response.headers()
                .firstValue("Content-Type")
                .orElse(null);
    }
}
