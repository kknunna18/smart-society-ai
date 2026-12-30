package com.example.smartsocietyai.resident.ai;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ResidentRegistrationAiToolsDraftStoreTest {
 @Test void draftIsConsumedOnce(){
  var draft=new ResidentRegistrationAiTools.Draft("Rahul","Sharma","rahul@example.com","9876543210",11L,22L,33L,"conv");
  ResidentRegistrationAiTools.RegistrationDraftStore.put("ref",draft);
  assertEquals(draft,ResidentRegistrationAiTools.RegistrationDraftStore.remove("ref"));
  assertNull(ResidentRegistrationAiTools.RegistrationDraftStore.remove("ref"));
 }
}