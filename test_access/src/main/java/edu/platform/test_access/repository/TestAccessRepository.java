package edu.platform.test_access.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.platform.test_access.entity.TestAccess;

public interface TestAccessRepository extends JpaRepository<TestAccess, Long> {}