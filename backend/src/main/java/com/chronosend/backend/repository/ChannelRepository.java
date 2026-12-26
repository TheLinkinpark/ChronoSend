package com.chronosend.backend.repository;

import com.chronosend.backend.entity.Channel;
import com.chronosend.backend.enums.Platform;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChannelRepository extends JpaRepository<Channel, Long> {
    List<Channel> findByUserId(Long userId);
    Optional<Channel> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndPlatformAndAccountIdentifier(Long userId, Platform platform, String accountIdentifier);
}