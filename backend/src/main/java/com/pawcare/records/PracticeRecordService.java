package com.pawcare.records;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PracticeRecordService {
    private static final List<String> CATEGORIES = List.of(
            "appointments", "patients", "records", "billing", "inventory");

    private final PracticeRecordRepository records;

    public PracticeRecordService(PracticeRecordRepository records) {
        this.records = records;
    }

    @Transactional(readOnly = true)
    public List<PracticeRecord> list(String category) {
        return records.findAllByCategoryOrderByCreatedAtDesc(normalizeCategory(category));
    }

    @Transactional
    public PracticeRecord create(
            String category,
            String name,
            String detail,
            String status,
            String meta) {
        return records.save(new PracticeRecord(
                normalizeCategory(category), name.trim(), detail.trim(), status.trim(), meta.trim()));
    }

    @Transactional
    public void delete(String category, UUID id) {
        PracticeRecord record = records.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found."));
        if (!record.getCategory().equals(normalizeCategory(category))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found.");
        }
        records.delete(record);
    }

    private String normalizeCategory(String category) {
        String normalized = category.toLowerCase(java.util.Locale.ROOT);
        if (!CATEGORIES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown record category.");
        }
        return normalized;
    }
}
