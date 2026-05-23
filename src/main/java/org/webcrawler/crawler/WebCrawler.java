package org.webcrawler.crawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/* Main orchestrator */
public class WebCrawler {
    private static final Logger log =
            LoggerFactory.getLogger(WebCrawler.class);

    public void crawl() {
        log.info("Crawler started");
    }

}
