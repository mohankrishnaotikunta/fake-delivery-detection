package com.delivery.verify.repo;

import com.delivery.verify.model.AuditEvent;
import java.util.Collection;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditEventRepository extends MongoRepository<AuditEvent, String> {
    List<AuditEvent> findByScannedByOrderByTimestampDesc(String scannedBy);
    List<AuditEvent> findByPackageIdInOrderByTimestampDesc(Collection<String> packageIds);
}
