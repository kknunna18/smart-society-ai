package com.example.smartsocietyai.ai.conversation.controller;
import com.example.smartsocietyai.ai.conversation.dto.*;
import com.example.smartsocietyai.ai.conversation.service.AiConversationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/ai/conversations")
@RequiredArgsConstructor
public class AiConversationController {
 private final AiConversationService service;
 @GetMapping public List<AiConversationSummary> list(@RequestParam Long societyId) { return service.list(societyId); }
 @GetMapping("/{conversationId}/messages")
 public List<AiConversationMessageResponse> messages(@PathVariable String conversationId, @RequestParam Long societyId) {
  return service.messages(conversationId, societyId);
 }
 @PatchMapping("/{conversationId}")
 public AiConversationSummary rename(@PathVariable String conversationId, @RequestParam Long societyId, @Valid @RequestBody RenameRequest request) {
  return service.rename(conversationId, societyId, request.title());
 }
 @DeleteMapping("/{conversationId}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void delete(@PathVariable String conversationId, @RequestParam Long societyId) { service.delete(conversationId, societyId); }
 public record RenameRequest(@NotBlank @Size(max=120) String title) {}
}