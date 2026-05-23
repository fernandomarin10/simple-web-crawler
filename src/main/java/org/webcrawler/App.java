package org.webcrawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.webcrawler.crawler.CrawlerWorker;
import org.webcrawler.crawler.WebCrawler;
import org.webcrawler.fetcher.HttpClientUrlFetcher;
import org.webcrawler.fetcher.UrlFetcher;
import org.webcrawler.parser.HtmlExtractor;
import org.webcrawler.parser.JsoupHtmlExtractor;
import picocli.CommandLine;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@CommandLine.Command(
        name = "crawler",
        mixinStandardHelpOptions = true,
        version = "1.0",
        description = "A concurrent Web Crawler"
)
public class App implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(App.class);

    @CommandLine.Parameters(index = "0", description = "The initial URL to crawl (e.g., https://example.com)")
    private URI startUri;

    @CommandLine.Option(names = {"-c", "--concurrency"}, description = "Maximum concurrency limit", defaultValue = "10")
    private int maxConcurrency;

    @CommandLine.Option(names = {"-t", "--timeout"}, description = "Request timeout in seconds", defaultValue = "10")
    private int timeoutSeconds;

    static void main(String[] args) {
        int exitCode = new CommandLine(new App()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        if (startUri.getScheme() == null || startUri.getHost() == null) {
            log.error("Invalid URL: The URI must include a valid scheme (http:// or https://) and a host.");
            System.exit(1);
        }

        HttpClient httpClient = HttpClient.newHttpClient();

        UrlFetcher fetcher = new HttpClientUrlFetcher(
                httpClient,
                Duration.ofSeconds(timeoutSeconds)
        );

        HtmlExtractor extractor = new JsoupHtmlExtractor();

        CrawlerWorker worker = new CrawlerWorker(
                fetcher,
                extractor,
                startUri.getHost()
        );

        log.info("Starting crawler for domain: [{}] with max concurrency: {} and timeout: {}s",
                startUri.getHost(), maxConcurrency, timeoutSeconds);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            WebCrawler crawler = new WebCrawler(
                    worker,
                    executor,
                    maxConcurrency
            );

            crawler.crawl(startUri);
            log.info("Crawl execution completed successfully.");
        } catch (Exception e) {
            log.error("An unexpected error occurred during execution: ", e);
            System.exit(1);
        }
    }
}
