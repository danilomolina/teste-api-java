package com.materimperium.repository;

import com.materimperium.model.RecordSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecordSummaryRepository extends JpaRepository<RecordSummary, Long> {

    List<RecordSummary> findByFileUploadId(String fileUploadId);
}
