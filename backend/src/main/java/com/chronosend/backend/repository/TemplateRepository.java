// repository/TemplateRepository.java
package com.chronosend.backend.repository;

import com.chronosend.backend.entity.Template;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TemplateRepository extends JpaRepository<Template, Long> {
    List<Template> findByUserId(Long userId);
    Optional<Template> findByIdAndUserId(Long id, Long userId);
}