package com.chronosend.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.chronosend.backend.entity.Channel;

public interface ChannelRepository extends JpaRepository<Channel, Long> {
    List<Channel> findByUserId(Long userId);
    Optional<Channel> findByIdAndUserId(Long id, Long userId);
}