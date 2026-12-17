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
 public void recordExchange(String id, Long societyId, String userText, String answer) {
  Long uid = currentUser.getCurrentUserId(); authorize(uid, societyId);
  AiConversation c = conversations.findByPublicIdAndUserIdAndSocietyId(id, uid, societyId).orElseGet(() -> {
   AiConversation n = new AiConversation(); n.setPublicId(id); n.setUserId(uid);
   n.setSocietyId(societyId); n.setTitle(title(userText)); return conversations.save(n);
  });
  save(c, "user", userText); save(c, "assistant", answer == null ? "" : answer);
  conversations.save(c);
  List<Long> retained = conversations.findTop10ByUserIdAndSocietyIdOrderByUpdatedAtDesc(uid, societyId)
   .stream().map(AiConversation::getId).toList();
  if (!retained.isEmpty()) conversations.deleteByUserIdAndSocietyIdAndIdNotIn(uid, societyId, retained);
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