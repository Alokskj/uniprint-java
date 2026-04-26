package com.uniprint.repository;

import com.uniprint.entity.PrintJob;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for PrintJob entity operations
 */
@Repository
public interface PrintJobRepository extends MongoRepository<PrintJob, String> {

    /**
     * Find all print jobs by user ID
     * @param userId User's ID
     * @return List of print jobs
     */
    List<PrintJob> findByUserId(String userId);

    /**
     * Find print jobs by status
     * @param status Print job status
     * @return List of print jobs with given status
     */
    List<PrintJob> findByStatus(PrintJob.PrintStatus status);

    /**
     * Find print jobs by user ID and status
     * @param userId User's ID
     * @param status Print job status
     * @return List of print jobs
     */
    List<PrintJob> findByUserIdAndStatus(String userId, PrintJob.PrintStatus status);
}
