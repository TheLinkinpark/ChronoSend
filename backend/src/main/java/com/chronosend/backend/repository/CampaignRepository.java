// repository/CampaignRepository.java
package com.chronosend.backend.repository;

import com.chronosend.backend.entity.Campaign;
import com.chronosend.backend.enums.CampaignStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByUserId(Long userId);
    Optional<Campaign> findByIdAndUserId(Long id, Long userId);
    List<Campaign> findByStatusAndScheduledAtLessThanEqual(CampaignStatus status, LocalDateTime now);
}