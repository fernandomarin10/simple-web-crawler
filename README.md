# Concurrent Web Crawler

A high-performance CLI web crawler built with **Java 25** and **Maven**, leveraging **Virtual Threads** for lightweight, scalable asynchronous execution. Given a starting URL, it recursively visits all pages on the same subdomain.

---

## Architectural Layout

*   **`UrlFetcher`**: Handles the network layer and isolates HTTP execution/timeouts.
*   **`HtmlExtractor`**: Parses raw text and extracts `<a>` anchor links using Jsoup.
*   **`CrawlerWorker`**: Coordinates single tasks, filters out non-HTML responses, and discards external domains.
*   **`WebCrawler`**: The central orchestrator. Uses an ephemeral Virtual Thread per link, a `Semaphore` to bound network concurrency, and a `Phaser` to track dynamic lifecycle termination safely.

---

## Setup & Execution

Extract the project ZIP archive and run these commands from the project root folder:

### 1. Build and Package
```bash
mvn clean package -Dmaven.plugins.shade.resource.ManifestResourceTransformer.mainClass="org.webcrawler.App"
```
### 2. Run the Application
```bash
java -jar target/webcrawler-1.0-SNAPSHOT.jar [https://crawlme.example.com](https://crawlme.example.com) -c 15 -t 5
```

### Options
*   `-c, --concurrency` : Maximum simultaneous network connections (Default: `10`).
*   `-t, --timeout`     : Request timeout limit in seconds (Default: `10`).
*   `-h, --help`        : Displays usage documentation.

---

### Design Trade-offs
*   **No `robots.txt` Support**: Does not evaluate or respect domain crawl policies.
*   **Content-Type Trust**: Relies on response header flags to filter HTML content instead of validating raw magic bytes.
*   **In-Memory State**: Tracks visited URLs in a local heap memory `ConcurrentHashMap`. Scalability across distinct processes or executions would require a distributed state layer like Redis.
*   **No Telemetry**: Throughput and latency metrics are omitted in favor of standard structured logging output.