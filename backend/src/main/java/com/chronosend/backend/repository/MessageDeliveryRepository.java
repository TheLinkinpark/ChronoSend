// repository/MessageDeliveryRepository.java
package com.chronosend.backend.repository;

import com.chronosend.backend.entity.MessageDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MessageDeliveryRepository extends JpaRepository<MessageDelivery, Long> {
    List<MessageDelivery> findByCampaignId(Long campaignId);
    Optional<MessageDelivery> findByExternalMessageId(String externalMessageId);
}