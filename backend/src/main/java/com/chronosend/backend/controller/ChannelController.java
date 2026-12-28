package com.chronosend.backend.controller;

import com.chronosend.backend.dto.ChannelResponse;
import com.chronosend.backend.dto.CreateChannelRequest;
import com.chronosend.backend.dto.TestSendRequest;
import com.chronosend.backend.dto.TestSendResponse;
import com.chronosend.backend.dto.UpdateChannelRequest;
import com.chronosend.backend.gateway.TelegramChatPreview;
import com.chronosend.backend.security.CustomUserDetails;
import com.chronosend.backend.service.ChannelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;

    @PostMapping
    public ResponseEntity<ChannelResponse> create(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody CreateChannelRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(channelService.createChannel(currentUser.getId(), request));
    }

    @GetMapping
    public ResponseEntity<List<ChannelResponse>> list(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(channelService.listChannels(currentUser.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChannelResponse> getById(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(channelService.getChannel(currentUser.getId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ChannelResponse> update(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id,
            @Valid @RequestBody UpdateChannelRequest request
    ) {
        return ResponseEntity.ok(channelService.updateChannel(currentUser.getId(), id, request));
    }

    @PostMapping("/{id}/verify")
    public ResponseEntity<ChannelResponse> verify(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(channelService.verifyChannel(currentUser.getId(), id));
    }

    @PostMapping("/{id}/test-send")
    public ResponseEntity<TestSendResponse> testSend(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id,
            @Valid @RequestBody TestSendRequest request
    ) {
        return ResponseEntity.ok(channelService.sendTestMessage(currentUser.getId(), id, request));
    }

    @GetMapping("/{id}/telegram-chats")
    public ResponseEntity<List<TelegramChatPreview>> getTelegramChats(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(channelService.getTelegramChats(currentUser.getId(), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long id
    ) {
        channelService.deleteChannel(currentUser.getId(), id);
        return ResponseEntity.noContent().build();
    }
}