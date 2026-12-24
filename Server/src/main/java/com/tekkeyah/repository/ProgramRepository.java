package com.tekkeyah.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tekkeyah.model.entity.Program;

public interface ProgramRepository extends JpaRepository<Program, Integer> {
}
