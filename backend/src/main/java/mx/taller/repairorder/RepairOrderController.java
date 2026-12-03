package mx.taller.repairorder;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/repair-orders")
public class RepairOrderController {
 private final RepairOrderService service;
 public RepairOrderController(RepairOrderService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public RepairOrderDtos.Result create(@Valid @RequestBody RepairOrderDtos.Create request,@RequestHeader(value="Authorization",required=false) String authorization){return service.create(request,authorization);}
 @GetMapping public RepairOrderDtos.PageResult list(@RequestParam Long workshopId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="10") int size,@RequestParam(required=false) RepairOrderStatus status,@RequestHeader(value="Authorization",required=false) String authorization){return service.list(workshopId,page,size,status,authorization);}
 @GetMapping("/{id}") public RepairOrderDtos.Detail detail(@PathVariable Long id,@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return service.detail(id,workshopId,authorization);}
 @PutMapping("/{id}/reception") public RepairOrderDtos.Result updateReception(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.Reception request,@RequestHeader(value="Authorization",required=false) String authorization){return service.updateReception(id,workshopId,request,authorization);}
 @PostMapping("/{id}/evidence") public RepairOrderDtos.Result addEvidence(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.EvidenceInput request,@RequestHeader(value="Authorization",required=false) String authorization){return service.addEvidence(id,workshopId,request,authorization);}
 @GetMapping("/assignees") public List<RepairOrderDtos.AssigneeInfo> assignees(@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return service.assignees(workshopId,authorization);}
 @PatchMapping("/{id}/assignee") public RepairOrderDtos.Result assign(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.Assign request,@RequestHeader(value="Authorization",required=false) String authorization){return service.assign(id,workshopId,request,authorization);}
 @PatchMapping("/{id}/diagnosis") public RepairOrderDtos.Result diagnosis(@PathVariable Long id,@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return service.sendToDiagnosis(id,workshopId,authorization);}
 @PostMapping("/{id}/quotation") public RepairOrderDtos.Result quote(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.QuotationInput request,@RequestHeader(value="Authorization",required=false) String authorization){return service.quote(id,workshopId,request,authorization);}
 @PostMapping("/{id}/checklist") public RepairOrderDtos.Result checklist(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.ChecklistInput request,@RequestHeader(value="Authorization",required=false) String authorization){return service.checklist(id,workshopId,request,authorization);}
 @PatchMapping("/{id}/quotations/{quotationId}/decision") public RepairOrderDtos.Result decide(@PathVariable Long id,@PathVariable Long quotationId,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.QuotationDecisionInput request,@RequestHeader(value="Authorization",required=false) String authorization){return service.decideQuotation(id,quotationId,workshopId,request,authorization);}
 @PatchMapping("/{id}/complete") public RepairOrderDtos.Result complete(@PathVariable Long id,@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return service.complete(id,workshopId,authorization);}
 @GetMapping(value="/{id}/quotation.pdf",produces="application/pdf") public ResponseEntity<byte[]> quotationPdf(@PathVariable Long id,@RequestParam Long workshopId,@RequestParam(required=false) Long quotationId,@RequestHeader(value="Authorization",required=false) String authorization){byte[] pdf=service.quotationPdf(id,workshopId,quotationId,authorization);return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"cotizacion-"+id+".pdf\"").contentType(MediaType.APPLICATION_PDF).body(pdf);}
 @GetMapping(value="/{id}/checklist.pdf",produces="application/pdf") public ResponseEntity<byte[]> checklistPdf(@PathVariable Long id,@RequestParam Long workshopId,@RequestHeader(value="Authorization",required=false) String authorization){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"checklist-"+id+".pdf\"").contentType(MediaType.APPLICATION_PDF).body(service.checklistPdf(id,workshopId,authorization));}
 @PatchMapping("/{id}/cancel") public RepairOrderDtos.Result cancel(@PathVariable Long id,@RequestParam Long workshopId,@Valid @RequestBody RepairOrderDtos.Cancel request,@RequestHeader(value="Authorization",required=false) String authorization){return service.cancel(id,workshopId,request,authorization);}
}
