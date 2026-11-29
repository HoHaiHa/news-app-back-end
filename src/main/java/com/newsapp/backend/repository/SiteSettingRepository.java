package com.newsapp.backend.repository;

import com.newsapp.backend.domain.SiteSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteSettingRepository extends JpaRepository<SiteSetting, String> { }
