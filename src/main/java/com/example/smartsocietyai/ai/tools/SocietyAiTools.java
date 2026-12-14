
package com.example.smartsocietyai.ai.tools;

import com.example.smartsocietyai.ai.context.ConversationContext;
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


    // --------------------------------------------------
    // 1. GET SOCIETY DETAILS
    // --------------------------------------------------

    @Tool(description = "Get society details using society ID")
    public String getSocietyDetails(
            @ToolParam(description = "Unique society ID")
            Long societyId) {

        return aiAuditService.execute(
                "getSocietyDetails",
                () -> {

                    Society society =
                            societyService.getSocietyById(societyId);

                    if (society == null ||
                            !Boolean.TRUE.equals(society.getActive())) {

                        throw new IllegalArgumentException(
                                "Society not found or inactive"
                        );
                    }

                    return """
                            Society Details:
                            Society ID: %s
                            Society Name: %s
                            Society Code: %s
                            """.formatted(
                            society.getId(),
                            society.getName(),
                            society.getCode()
                    );
                }
        );
    }


    // --------------------------------------------------
    // 2. GET RESIDENT COUNT
    // --------------------------------------------------

    @Tool(description = """
            Get the number of residents registered in an active society.
            Use this when the user asks how many residents live
            in a particular society.
            """)
    public String getResidentCount(

            @ToolParam(description = "Unique society ID")
            Long societyId) {

        return aiAuditService.execute(
                "getResidentCount",
                () -> {

                    Society society =
                            societyService.getSocietyById(societyId);

                    if (society == null ||
                            !Boolean.TRUE.equals(society.getActive())) {

                        throw new IllegalArgumentException(
                                "Society not found or inactive"
                        );
                    }

                    long count =
                            residentService.countResidentsBySocietyId(
                                    societyId
                            );

                    return "Society " + society.getName()
                            + " has " + count
                            + " registered residents.";
                }
        );
    }


    // --------------------------------------------------
    // 3. GET PENDING PAYMENT COUNT
    // --------------------------------------------------

    @Tool(description = """
            Get the number of pending apartment maintenance payments
            for an active society.
            """)
    public String getPendingPaymentCount(

            @ToolParam(description = "Unique society ID")
            Long societyId) {

        return aiAuditService.execute(
                "getPendingPaymentCount",
                () -> {

                    Society society =
                            societyService.getSocietyById(societyId);

                    if (society == null ||
                            !Boolean.TRUE.equals(society.getActive())) {

                        throw new IllegalArgumentException(
                                "Society not found or inactive"
                        );
                    }

                    long count =
                            paymentService.countPendingPaymentsBySocietyId(
                                    societyId
                            );

                    return "Society " + society.getName()
                            + " has " + count
                            + " pending payments.";
                }
        );
    }


    // --------------------------------------------------
    // 4. PREPARE MAINTENANCE PAYMENT
    // --------------------------------------------------

    @Tool(description = """
            Prepare a monthly maintenance payment for an apartment.
            
            This tool DOES NOT create an actual payment.
            It only prepares the payment and returns a confirmation ID.
            
            Collect:
            1. Apartment number.
            2. Society ID.
            3. Payment amount.
            4. Payment description.
            5. Due date.
            6. Billing period in YYYY-MM format.
            
            Always ask the user to review and explicitly confirm
            the complete payment details.
            """)
    public String prepareMaintenancePayment(

            @ToolParam(description = "Apartment number, for example A101")
            String apartmentNumber,

            @ToolParam(description = "Society ID")
            Long societyId,

            @ToolParam(description = "Payment amount")
            BigDecimal amount,

            @ToolParam(description = "Payment description")
            String description,

            @ToolParam(description = "Payment due date YYYY-MM-DD")
            LocalDate dueDate,

            @ToolParam(description = "Maintenance billing period YYYY-MM, for example 2026-12")
            String billingPeriod) {

        return aiAuditService.execute(
                "prepareMaintenancePayment",
                () -> {

                    String conversationId =
                            ConversationContext.get();

                    PendingPaymentAction action =
                            pendingPaymentService.preparePayment(
                                    conversationId,
                                    apartmentNumber,
                                    societyId,
                                    amount,
                                    description,
                                    dueDate,
                                    billingPeriod
                            );

                    return """
                            PAYMENT PREPARED - NOT CREATED.
                            
                            Confirmation ID: %s
                            Society: %s
                            Apartment: %s
                            Amount: ₹%s
                            Description: %s
                            Due date: %s
                            Billing period: %s
                            
                            This payment has NOT been created.
                            
                            Awaiting explicit user confirmation.
                            """.formatted(
                            action.getId(),
                            action.getApartment().getSociety().getName(),
                            action.getApartment().getApartmentNumber(),
                            action.getAmount(),
                            action.getDescription(),
                            action.getDueDate(),
                            action.getBillingPeriod()
                    );
                }
        );
    }
}