package com.tekkeyah.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tekkeyah.model.entity.Task;

public interface TaskRepository extends JpaRepository<Task, Integer> {

    java.util.List<Task> findByCompletedFalse();
}
