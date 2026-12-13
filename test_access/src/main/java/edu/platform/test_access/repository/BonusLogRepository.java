package edu.platform.test_access.repository;

import edu.platform.test_access.entity.BonusLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonusLogRepository extends JpaRepository<BonusLog, Long> {}