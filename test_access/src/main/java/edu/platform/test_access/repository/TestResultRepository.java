package edu.platform.test_access.repository;

import edu.platform.test_access.entity.TestResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestResultRepository extends JpaRepository<TestResult, Long> {}