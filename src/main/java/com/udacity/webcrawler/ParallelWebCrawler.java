package com.udacity.webcrawler;

import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.parser.PageParser;
import com.udacity.webcrawler.parser.PageParserFactory;

import javax.inject.Inject;
import javax.inject.Provider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A concrete implementation of {@link WebCrawler} that runs multiple threads on a
 * {@link ForkJoinPool} to fetch and process multiple web pages in parallel.
 */
final class ParallelWebCrawler implements WebCrawler {
  private final Clock clock;
  private final Duration timeout;
  private final int popularWordCount;
  private final ForkJoinPool pool;

  private final PageParserFactory parserFactory;
  private final int maxDepth;
  private final List<Pattern> ignoredUrls;


  @Inject
  ParallelWebCrawler(
      Clock clock,
      PageParserFactory parserFactory,
      @Timeout Duration timeout,
      @PopularWordCount int popularWordCount,
      @MaxDepth int maxDepth,
      @IgnoredUrls List<Pattern> ignoredUrls,
      @TargetParallelism int threadCount) {
    this.clock = clock;
    this.timeout = timeout;
    this.popularWordCount = popularWordCount;
    this.parserFactory = parserFactory;
    this.maxDepth = maxDepth;
    this.ignoredUrls = ignoredUrls;
    this.pool = new ForkJoinPool(Math.min(threadCount, getMaxParallelism()));
  }

  @Override
  public CrawlResult crawl(List<String> startingUrls) {
    if (startingUrls == null || startingUrls.isEmpty()|| maxDepth == 0) {
      return new CrawlResult.Builder()
              .setWordCounts(Map.of())
              .setUrlsVisited(0)
              .build();
    }
//    if (maxDepth == 0) {
//      return new CrawlResult.Builder()
//              .setWordCounts(Map.of())
//              .setUrlsVisited(0)
//              .build();
//    }
    Instant deadline = clock.instant().plus(timeout);

    Map<String,Integer> wordCounts = new ConcurrentHashMap<>();
    Set<String> visitedUrls = ConcurrentHashMap.newKeySet();

    for (String url : startingUrls) {
      pool.invoke(new CrawlTask(url, maxDepth, deadline, wordCounts, visitedUrls));
    }

    return new CrawlResult.Builder()
        .setWordCounts(WordCounts.sort(wordCounts, popularWordCount))
        .setUrlsVisited(visitedUrls.size())
            .build();
  }

  @Override
  public int getMaxParallelism() {
    return Runtime.getRuntime().availableProcessors();
  }


  private class CrawlTask extends RecursiveAction {
    private final String url;
    private final int depth;
    private final Instant deadline;
    private final Map<String, Integer> wordCounts;
    private final Set<String> visitedUrls;

    CrawlTask(String url, int depth, Instant deadline, Map<String, Integer> wordCounts, Set<String> visitedUrls) {
      this.url = url;
      this.depth = depth;
      this.deadline = deadline;
      this.wordCounts = wordCounts;
      this.visitedUrls = visitedUrls;
    }

    @Override
    protected void compute() {
      if (depth == 0 || clock.instant().isAfter(deadline)){
        return;
      }
      if (ignoredUrls.stream().anyMatch(pattern -> pattern.matcher(url).matches())) {
        return;
      }
      if (!visitedUrls.add(url)){
        return;
      }
      var parser = parserFactory.get(url);
      var result = parser.parse();

      result.getWordCounts().forEach((word, count) ->
          wordCounts.merge(word, count, Integer::sum)
      );
      invokeAll(
              result.getLinks().stream()
                        .map(link -> new CrawlTask(link, depth - 1, deadline, wordCounts, visitedUrls))
                        .collect(Collectors.toList()));

    }
  }
}
