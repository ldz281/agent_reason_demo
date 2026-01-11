package org.example.controller;

import io.agentscope.core.message.Msg;
import org.example.dto.chat.ChatRequest;
import org.example.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    @Autowired
    private ChatService chatService;

    @PostMapping("/completion")
    public Flux<String> completion(@RequestBody ChatRequest request) {
        return chatService.chat(request);
    }
}
