package com.example.smartsocietyai.resident.ai;

import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.context.SelectedSocietyContext;
import com.example.smartsocietyai.auth.reposiotry.UserAccountRepository;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.example.smartsocietyai.resident.dto.ResidentRequest;
import com.example.smartsocietyai.resident.dto.ResidentResponse;
import com.example.smartsocietyai.resident.service.ResidentService;
import com.example.smartsocietyai.apartment.repository.ApartmentRepository;
import com.example.smartsocietyai.apartment.entity.Apartment;
import com.example.smartsocietyai.society.util.SocietyRoles;
import com.example.smartsocietyai.society.service.SocietyAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import java.util.Locale;
import java.util.UUID;

/** Two-step resident registration: validation/preparation, then explicit confirmation. */
@Component
@RequiredArgsConstructor
public class ResidentRegistrationAiTools {
    private final ApartmentRepository apartments;
    private final ResidentService residents;
    private final SocietyAuthorizationService authorization;
    private final CurrentUserService currentUser;
    private final UserAccountRepository accounts;

    @Tool(description = "Prepare a resident registration for the currently selected society. Collect first name, last name, email associated with an existing application user account, optional phone and apartment number. Validate management permission and apartment. Does not create a resident. Return a review summary and require explicit confirmation.")
    public String prepareResidentRegistration(
            @ToolParam(description="Resident first name") String firstName,
            @ToolParam(description="Resident last name") String lastName,
            @ToolParam(description="Email for an existing application user account") String email,
            @ToolParam(description="Optional resident phone") String phone,
            @ToolParam(description="Apartment number in the active society") String apartmentNumber) {
        Long societyId=SelectedSocietyContext.getRequired();
        Long userId=currentUser.getCurrentUserId();
        authorization.validateSocietyAccess(userId,societyId,SocietyRoles.MANAGEMENT);
        if(blank(firstName)||blank(lastName)||blank(email)||blank(apartmentNumber))
            return "REGISTRATION_INCOMPLETE: first name, last name, email and apartment number are required.";
        String normalizedEmail=email.trim().toLowerCase(Locale.ROOT);
        if(accounts.findByEmail(normalizedEmail).isEmpty())
            return "ACCOUNT_NOT_FOUND: No existing user account matches this email. Verify the email or ask the resident to create an account first.";
        Apartment apartment=apartments.findAccessibleApartment(userId,apartmentNumber.trim(),societyId)
                .orElseThrow(()->new IllegalArgumentException("Apartment not found or unavailable in the active society."));
        String reference=UUID.randomUUID().toString();
        RegistrationDraftStore.put(reference,new Draft(firstName.trim(),lastName.trim(),normalizedEmail,
                phone==null?null:phone.trim(),apartment.getId(),societyId,userId,ConversationContext.get()));
        return "REGISTRATION_AWAITING_CONFIRMATION. Reference: "+reference+". Review: "
                +firstName.trim()+" "+lastName.trim()+"; apartment "+apartment.getApartmentNumber()
                +"; email "+normalizedEmail+"; phone "+(blank(phone)?"not provided":phone.trim())
                +". Ask for explicit confirmation. Do not claim this resident is registered yet.";
    }

    @Tool(description="Create the resident only after the user explicitly confirms the pending resident registration. Use the exact reference returned by prepareResidentRegistration.")
    public String confirmResidentRegistration(
            @ToolParam(description="Reference returned by prepareResidentRegistration") String registrationReference) {
        Draft draft=RegistrationDraftStore.remove(registrationReference);
        if(draft==null)return "REGISTRATION_EXPIRED: Please start registration again.";
        if(!draft.userId().equals(currentUser.getCurrentUserId())
                ||!draft.societyId().equals(SelectedSocietyContext.getRequired())
                ||!java.util.Objects.equals(draft.conversationId(),ConversationContext.get()))
            throw new AccessDeniedException("Registration draft does not belong to this user, society or conversation.");
        authorization.validateSocietyAccess(draft.userId(),draft.societyId(),SocietyRoles.MANAGEMENT);
        ResidentResponse created=residents.createResident(draft.apartmentId(),
                new ResidentRequest(draft.firstName(),draft.lastName(),draft.email(),draft.phone()));
        return "REGISTRATION_COMPLETED: Resident "+created.firstName()+" "+created.lastName()
                +" registered successfully. Resident ID: "+created.id()+".";
    }

    private static boolean blank(String value){return value==null||value.isBlank();}
    private record Draft(String firstName,String lastName,String email,String phone,Long apartmentId,
                         Long societyId,Long userId,String conversationId){}
    /** Temporary bounded draft cache; replace with persistent, expiring storage before multi-instance deployment. */
    static final class RegistrationDraftStore {
        private static final java.util.concurrent.ConcurrentHashMap<String,Entry> DRAFTS=new java.util.concurrent.ConcurrentHashMap<>();
        private static final long TTL=10*60*1000L;
        static void put(String key,Draft draft){DRAFTS.put(key,new Entry(draft,System.currentTimeMillis()));}
        static Draft remove(String key){Entry e=DRAFTS.remove(key);return e==null||System.currentTimeMillis()-e.createdAt()>TTL?null:e.draft();}
        private record Entry(Draft draft,long createdAt){}
    }
}