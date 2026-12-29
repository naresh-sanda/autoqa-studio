package com.autoqa.studio.authoring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestStepRepository extends JpaRepository<TestStepEntity, String> {
    List<TestStepEntity> findByTestCaseIdOrderByStepOrderAsc(String testCaseId);
    void deleteByTestCaseId(String testCaseId);
}
