package com.example.smartsocietyai.ai.tools;

import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.context.SelectedSocietyContext;
import com.example.smartsocietyai.auth.service.AiAuditService;
import com.example.smartsocietyai.payment.entity.PendingPaymentAction;
import com.example.smartsocietyai.payment.service.PaymentService;
import com.example.smartsocietyai.payment.service.PendingPaymentService;
import com.example.smartsocietyai.resident.service.ResidentService;
import com.example.smartsocietyai.society.entity.Society;
import com.example.smartsocietyai.society.service.SocietyService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class SocietyAiTools {

    private final SocietyService societyService;
    private final ResidentService residentService;
    private final PaymentService paymentService;
    private final PendingPaymentService pendingPaymentService;
    private final AiAuditService aiAuditService;

    @Tool(description = "Get details for the society currently selected in the application. The society scope is supplied by the authenticated application request.")
    public String getSocietyDetails() {
        return aiAuditService.execute("getSocietyDetails", () -> {
            Long societyId = SelectedSocietyContext.getRequired();
            Society society = societyService.getSocietyById(societyId);
            return "Society Details:\nSociety ID: " + society.getId()
                    + "\nSociety Name: " + society.getName()
                    + "\nSociety Code: " + society.getCode();
        });
    }

    @Tool(description = "Get the number of active residents in the society currently selected in the application.")
    public String getResidentCount() {
        return aiAuditService.execute("getResidentCount", () -> {
            Long societyId = SelectedSocietyContext.getRequired();
            Society society = societyService.getSocietyById(societyId);
            long count = residentService.countResidentsBySocietyId(societyId);
            return "Society " + society.getName() + " has " + count + " active residents.";
        });
    }

    @Tool(description = "Get the number of pending maintenance payments in the society currently selected in the application.")
    public String getPendingPaymentCount() {
        return aiAuditService.execute("getPendingPaymentCount", () -> {
            Long societyId = SelectedSocietyContext.getRequired();
            Society society = societyService.getSocietyById(societyId);
            long count = paymentService.getPendingPaymentCount(societyId);
            return "There are " + count + " pending payments visible to your account in "
                    + society.getName() + ".";
        });
    }

    @Tool(description = "Prepare a monthly maintenance payment for an apartment in the society currently selected in the application. This does not create a payment. Collect apartment number, amount, description, due date and billing period. Always ask for explicit confirmation.")
    public String prepareMaintenancePayment(
            @ToolParam(description = "Apartment number, for example A101") String apartmentNumber,
            @ToolParam(description = "Payment amount") BigDecimal amount,
            @ToolParam(description = "Payment description") String description,
            @ToolParam(description = "Payment due date YYYY-MM-DD") LocalDate dueDate,
            @ToolParam(description = "Billing period YYYY-MM, for example 2026-12") String billingPeriod) {

        return aiAuditService.execute("prepareMaintenancePayment", () -> {
            Long selectedSocietyId = SelectedSocietyContext.getRequired();
            String conversationId = ConversationContext.get();
            PendingPaymentAction action = pendingPaymentService.preparePayment(
                    conversationId, apartmentNumber, selectedSocietyId, amount,
                    description, dueDate, billingPeriod);
            return "PAYMENT PREPARED - NOT CREATED.\n"
                    + "Society: " + action.getApartment().getSociety().getName() + "\n"
                    + "Apartment: " + action.getApartment().getApartmentNumber() + "\n"
                    + "Amount: ₹" + action.getAmount() + "\n"
                    + "Description: " + action.getDescription() + "\n"
                    + "Due date: " + action.getDueDate() + "\n"
                    + "Billing period: " + action.getBillingPeriod() + "\n\n"
                    + "This payment has NOT been created. A secure confirmation card will be displayed "
                    + "in the application. The user must review the details and explicitly confirm there. "
                    + "Do not ask the user to copy or provide an action ID.";
        });
    }
}
