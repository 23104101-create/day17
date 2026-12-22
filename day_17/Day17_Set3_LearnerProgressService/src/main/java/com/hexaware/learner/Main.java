package com.hexaware.learner;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        try (DbConnectionFactory factory = new DbConnectionFactory()) {
            LearnerDao dao = new LearnerDao(factory);
            LearnerService service = new LearnerService(dao);

            // Create a sample row. Use a unique email each time you run the program.
            String email = "demo-" + System.currentTimeMillis() + "@example.com";
            int newId = dao.create("Demo Learner", email, "Java", new BigDecimal("10.00"));
            System.out.println("Created learner ID: " + newId);
            System.out.println("Find by ID: " + dao.findById(newId));
            dao.updateProgress(newId, new BigDecimal("25.00"));
            System.out.println("After update: " + dao.findById(newId));

            System.out.println("\nRows from vw_learner_progress:");
            dao.findAllProgress().stream().limit(10).forEach(System.out::println);

            // Batch example: update up to 500 existing learner IDs.
            List<Integer> ids = new ArrayList<>();
            for (Learner learner : dao.findAllProgress()) ids.add(learner.learnerId());
            long start = System.nanoTime();
            int updated = dao.batchUpdateProgress(ids, new BigDecimal("40.00"));
            long batchMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            System.out.println("Batch rows updated: " + updated + ", elapsed: " + batchMillis + " ms");
            System.out.println("For a fair measurement, compare this with 500 individual updateProgress calls on the same dataset.");

            // Prepare 50 IDs. If fewer than 50 rows exist, the list contains only available IDs.
            List<Integer> fiftyIds = new ArrayList<>();
            for (Learner learner : dao.findAllProgress()) {
                fiftyIds.add(learner.learnerId());
                if (fiftyIds.size() == 50) break;
            }
            System.out.println("\nConcurrent learner records loaded: " +
                    service.loadFiftyConcurrently(fiftyIds).size());

            // Optional DELETE demonstration (uncomment to remove the demo row).
            // System.out.println("Deleted: " + dao.delete(newId));
        }
    }
}
