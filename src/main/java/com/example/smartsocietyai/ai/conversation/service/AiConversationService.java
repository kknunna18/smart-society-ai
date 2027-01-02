package com.example.smartsocietyai.ai.conversation.service;

import com.example.smartsocietyai.ai.conversation.dto.*;
import com.example.smartsocietyai.ai.conversation.entity.*;
import com.example.smartsocietyai.ai.conversation.repository.*;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import com.example.smartsocietyai.society.util.SocietyRoles;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AiConversationService {
 private static final int TITLE_LIMIT = 120;
 private final AiConversationRepository conversations;
 private final AiConversationMessageRepository messages;
 private final CurrentUserService currentUser;
 private final SocietyAuthorizationService authorization;

 @Transactional(readOnly = true)
 public List<AiConversationSummary> list(Long societyId) {
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  return conversations.findTop10ByUserIdAndSocietyIdOrderByUpdatedAtDesc(uid, societyId)
   .stream().map(c -> summary(c, lastMessage(c))).toList();
 }

 @Transactional(readOnly = true)
 public List<AiConversationMessageResponse> messages(String id, Long societyId) {
  AiConversation c = owned(id, societyId);
  return messages.findByConversationIdOrderByCreatedAtAscIdAsc(c.getId()).stream()
   .map(m -> new AiConversationMessageResponse(m.getRole(), m.getContent(), m.getCreatedAt())).toList();
 }

 @Transactional
 public void validateSocietyAccess(Long societyId) {
  Long uid = currentUser.getCurrentUserId();
  authorize(uid, societyId);
 }

 @Transactional
 public void appendMessage(String id, Long societyId, String role, String content) {
  if (id == null || id.isBlank() || id.length() > 100)
   throw new IllegalArgumentException("A valid conversation ID is required.");
  if (!"user".equals(role) && !"assistant".equals(role))
   throw new IllegalArgumentException("Conversation message role must be user or assistant.");
  if (content == null || content.isBlank() || content.length() > 20000)
   throw new IllegalArgumentException("Conversation message must contain 1 to 20000 characters.");
  Long uid = currentUser.getCurrentUserId();
  authorize(uid, societyId);
  AiConversation c = conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId).orElseGet(() -> {
   AiConversation n = new AiConversation(); n.setPublicId(id); n.setUserId(uid);
   n.setSocietyId(societyId); n.setTitle("user".equals(role) ? title(content) : "Voice conversation");
   return conversations.save(n);
  });
  save(c, role, content.trim());
  c.setUpdatedAt(LocalDateTime.now());
  conversations.save(c);
 }

 @Transactional
 public void startVoiceSession(String id, Long societyId, long maxDurationSeconds) {
  if (id == null || id.isBlank() || id.length() > 100 || maxDurationSeconds < 1 || maxDurationSeconds > 900)
   throw new IllegalArgumentException("Invalid voice session details.");
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  AiConversation conversation = conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId)
   .orElseGet(() -> {
    AiConversation created = new AiConversation(); created.setPublicId(id); created.setUserId(uid);
    created.setSocietyId(societyId); created.setTitle("Voice conversation");
    return conversations.save(created);
   });
  conversation.setVoiceSessionExpiresAt(LocalDateTime.now().plusSeconds(maxDurationSeconds));
  conversations.save(conversation);
 }

 @Transactional(readOnly = true)
 public void validateVoiceSessionActive(String id, Long societyId) {
  AiConversation conversation = owned(id, societyId);
  if (conversation.getVoiceSessionExpiresAt() == null
      || !conversation.getVoiceSessionExpiresAt().isAfter(LocalDateTime.now())) {
   throw new AccessDeniedException("This voice session has expired. Start a new voice session to continue.");
  }
 }

 @Transactional
 public void recordVoiceUsage(String id, Long societyId, long inputTokens, long outputTokens,
                              long durationSeconds, String model) {
  if (id == null || id.isBlank() || id.length() > 100
      || inputTokens < 0 || outputTokens < 0 || durationSeconds < 0
      || model == null || !model.matches("gpt-realtime-2\\.1(-mini)?")) {
   throw new IllegalArgumentException("Invalid voice usage details.");
  }
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  AiConversation c = conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId)
   .orElseThrow(() -> new AccessDeniedException("Conversation not found or access denied."));
  // Realtime usage includes audio and text. Until modality-level token details are
  // available, price the aggregate conservatively at the audio rates.
  java.math.BigDecimal inputRate = "gpt-realtime-2.1".equals(model)
   ? new java.math.BigDecimal("32") : new java.math.BigDecimal("10");
  java.math.BigDecimal outputRate = "gpt-realtime-2.1".equals(model)
   ? new java.math.BigDecimal("64") : new java.math.BigDecimal("20");
  java.math.BigDecimal cost = java.math.BigDecimal.valueOf(inputTokens).multiply(inputRate)
   .add(java.math.BigDecimal.valueOf(outputTokens).multiply(outputRate))
   .divide(new java.math.BigDecimal("1000000"), 8, java.math.RoundingMode.HALF_UP);
  c.setVoiceInputTokens(Math.max(c.getVoiceInputTokens(), inputTokens));
  c.setVoiceOutputTokens(Math.max(c.getVoiceOutputTokens(), outputTokens));
  c.setVoiceDurationSeconds(Math.max(c.getVoiceDurationSeconds(), durationSeconds));
  c.setVoiceEstimatedCostUsd(cost.max(c.getVoiceEstimatedCostUsd()));
  c.setVoiceModel(model);
  conversations.save(c);
 }

 @Transactional
 public void recordExchange(String id, Long societyId, String userText, String answer) {
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  AiConversation c = conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId).orElseGet(() -> {
   AiConversation n = new AiConversation(); n.setPublicId(id); n.setUserId(uid);
   n.setSocietyId(societyId); n.setTitle(title(userText)); return conversations.save(n);
  });
  save(c, "user", userText); save(c, "assistant", answer == null ? "" : answer);
  c.setUpdatedAt(LocalDateTime.now());
  conversations.save(c);
 }

 @Transactional
 public AiConversationSummary rename(String id, Long societyId, String title) {
  if (title == null || title.isBlank() || title.trim().length() > TITLE_LIMIT)
   throw new IllegalArgumentException("Title must contain 1 to 120 characters.");
  AiConversation c = owned(id, societyId); c.setTitle(title.trim());
  c = conversations.save(c); return summary(c, lastMessage(c));
 }

 @Transactional
 public void delete(String id, Long societyId) {
  AiConversation c = owned(id, societyId); messages.deleteByConversationId(c.getId()); conversations.delete(c);
 }

 private AiConversation owned(String id, Long societyId) {
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  return conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId)
   .orElseThrow(() -> new AccessDeniedException("Conversation not found or access denied."));
 }
 private void authorize(Long uid, Long sid) {
  authorization.validateSocietyAccess(uid, sid, SocietyRoles.ALL_MEMBERS);
 }
 private void save(AiConversation c, String role, String content) {
  AiConversationMessage m = new AiConversationMessage(); m.setConversation(c); m.setRole(role); m.setContent(content); messages.save(m);
 }
 private String lastMessage(AiConversation c) {
  List<AiConversationMessage> all = messages.findByConversationIdOrderByCreatedAtAscIdAsc(c.getId());
  return all.isEmpty() ? "" : all.get(all.size()-1).getContent();
 }
 private AiConversationSummary summary(AiConversation c, String last) {
  String preview = last == null ? "" : last.substring(0, Math.min(160, last.length()));
  return new AiConversationSummary(c.getPublicId(), c.getSocietyId(), c.getTitle(), preview, c.getCreatedAt(), c.getUpdatedAt());
 }
 private String title(String text) {
  if (text == null || text.isBlank()) return "New conversation";
  String s = text.trim().replaceAll("\\s+", " ");
  return s.substring(0, Math.min(TITLE_LIMIT, s.length()));
 }
}