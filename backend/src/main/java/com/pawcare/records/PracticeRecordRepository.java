package com.pawcare.records;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeRecordRepository extends JpaRepository<PracticeRecord, UUID> {
    List<PracticeRecord> findAllByCategoryOrderByCreatedAtDesc(String category);
}
