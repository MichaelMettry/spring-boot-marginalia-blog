package dev.marginalia.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publishes scheduled posts once their time has come. Runs in-process, which is fine for one instance; with several
 * instances a lock (for example ShedLock) would stop them publishing the same post twice.
 */
@Component
public class ScheduledPublisher {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPublisher.class);

    private final PostService postService;

    public ScheduledPublisher(PostService postService) {
        this.postService = postService;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.publish-interval:PT1M}")
    public void publishDuePosts() {
        int published = postService.publishDueScheduledPosts();
        if (published > 0) {
            log.info("Published {} scheduled post(s)", published);
        }
    }
}
