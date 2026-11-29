package com.newsapp.backend.repository;

import com.newsapp.backend.domain.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {
    Optional<Topic> findBySlugAndActiveTrue(String slug);
    List<Topic> findAllByActiveTrueOrderByTitleAsc();
    List<Topic> findAllByOrderByTitleAsc();
    boolean existsBySlugAndIdNot(String slug, Long id);
    boolean existsByEnglishSlugAndIdNot(String slug, Long id);
    Optional<Topic> findBySlug(String slug);
}
