package com.hexaware.learner;

import java.sql.SQLTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class LearnerService {
    private final LearnerDao dao;
    public LearnerService(LearnerDao dao) { this.dao = dao; }

    // Task 3: Callable returns a Learner; Future represents the pending result.
    public List<Learner> loadFiftyConcurrently(List<Integer> learnerIds) {
        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Future<Learner>> futures = new ArrayList<>();
        try {
            for (int id : learnerIds) {
                futures.add(executor.submit(() -> dao.loadWithRetry(id, 3)));
            }
            List<Learner> result = new ArrayList<>();
            for (Future<Learner> future : futures) {
                try {
                    Learner learner = future.get(8, TimeUnit.SECONDS);
                    if (learner != null) result.add(learner);
                } catch (TimeoutException e) {
                    future.cancel(true);
                    throw new LearnerProgressException("Timed out while loading learner progress.", e);
                } catch (ExecutionException e) {
                    throw new LearnerProgressException("A learner task failed.", e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new LearnerProgressException("Loading learners was interrupted.", e);
                }
            }
            return result;
        } finally {
            executor.shutdownNow();
        }
    }
}
