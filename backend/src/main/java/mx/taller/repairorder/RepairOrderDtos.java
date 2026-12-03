package mx.taller.repairorder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public final class RepairOrderDtos {
 public static final List<String> CHECKPOINTS=List.of("Frenos","Bolsas de aire","Niveles de aceite","Luces","Rotación de llantas","Filtro de aire","Batería","Refrigerante","Suspensión","Escáner básico");
 public record Create(@NotNull @Positive Long workshopId,@NotNull @Positive Long customerId,@NotNull @Positive Long vehicleId,@NotNull @PositiveOrZero Integer odometer,@Size(max=24) String fuelLevel,@NotBlank @Size(max=1500) String complaint,@Size(max=1500) String receptionNotes,@Size(max=4) List<@Valid EvidenceInput> evidence){}
 public record Reception(@NotNull @PositiveOrZero Integer odometer,@Size(max=24) String fuelLevel,@NotBlank @Size(max=1500) String complaint,@Size(max=1500) String receptionNotes){}
 public record EvidenceInput(@NotBlank @Size(max=4_200_000) String image){}
 public record Assign(@NotNull @Positive Long assigneeId){}
 public record Cancel(@NotBlank @Size(max=500) String reason){}
 public record QuotationInput(@NotBlank @Size(max=1500) String technicalDiagnosis,@NotEmpty @Size(max=50) List<@Valid QuotationLine> items,@Size(max=1000) String notes){}
 public record QuotationLine(@NotNull QuotationItemType type,@NotBlank @Size(max=250) String description,@NotNull @DecimalMin(value="0.01") @Digits(integer=8,fraction=2) BigDecimal quantity,@NotNull @DecimalMin(value="0.00") @Digits(integer=12,fraction=2) BigDecimal unitPrice){}
 public record ChecklistInput(@NotEmpty @Size(max=10) List<@Valid ChecklistLine> items){}
 public record ChecklistLine(@NotBlank @Size(max=80) String checkpoint,@NotNull ChecklistResult result,@NotBlank @Size(max=1000) String finding,@Size(max=1000) String recommendation,@Size(max=4_200_000) String evidence){}
 public record QuotationDecisionInput(@NotNull QuotationDecision decision,@NotBlank @Size(max=40) String channel,@Size(max=1000) String note){}
 public record Result(Long orderId,String folio,String message){}
 public record PageResult(List<Item> content,long totalElements,int totalPages,int page,int size){}
 public record Item(Long id,String folio,RepairOrderStatus status,Instant receivedAt,String customer,String plate,String vehicle,String assignee,Long assigneeId,String complaint){}
 public record Detail(Long id,String folio,RepairOrderStatus status,Instant receivedAt,Instant completedAt,Long workshopId,CustomerInfo customer,VehicleInfo vehicle,Integer odometer,String fuelLevel,String complaint,String receptionNotes,AssigneeInfo assignee,Instant sentToDiagnosisAt,String cancellationReason,List<Evidence> evidence,List<Audit> audit,List<QuotationView> quotations,List<ChecklistView> checklists,List<MailView> localMail){}
 public record CustomerInfo(Long id,String name,String phone,String email){}
 public record VehicleInfo(Long id,String plate,String brand,String model,Integer year,String color){}
 public record AssigneeInfo(Long id,String name,String role){}
 public record Evidence(Long id,String image,Instant createdAt,String actorEmail){}
 public record Audit(Long id,String action,String actorEmail,String detail,Instant date){}
 public record QuotationView(Long id,Integer version,Instant createdAt,String technicalDiagnosis,List<QuotationLineView> items,BigDecimal subtotal,BigDecimal iva,BigDecimal total,String notes,QuotationDecision decision,String decisionChannel,String decisionNote,Instant decidedAt){}
 public record QuotationLineView(QuotationItemType type,String description,BigDecimal quantity,BigDecimal unitPrice,BigDecimal amount){}
 public record ChecklistView(Long id,Instant createdAt,String actorEmail,boolean completed,List<ChecklistLineView> items){}
 public record ChecklistLineView(String checkpoint,ChecklistResult result,String finding,String recommendation,String evidence){}
 public record MailView(Long id,String recipient,String subject,String body,String attachments,Instant createdAt){}
 private RepairOrderDtos(){}
}
