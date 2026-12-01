package mx.taller.repairorder;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import mx.taller.customer.*;
import mx.taller.user.*;
import mx.taller.vehicle.*;
import mx.taller.workshop.WorkshopRepository;

@Service
public class RepairOrderService {
 private final RepairOrderRepository orders; private final OrderEvidenceRepository evidence; private final OrderAuditRepository audits; private final QuotationRepository quotations;
 private final CustomerRepository customers; private final CustomerWorkshopRepository customerWorkshops; private final VehicleRepository vehicles; private final WorkshopRepository workshops; private final UserRepository users; private final AuthGuardService guard;
 public RepairOrderService(RepairOrderRepository orders,OrderEvidenceRepository evidence,OrderAuditRepository audits,QuotationRepository quotations,CustomerRepository customers,CustomerWorkshopRepository customerWorkshops,VehicleRepository vehicles,WorkshopRepository workshops,UserRepository users,AuthGuardService guard){this.orders=orders;this.evidence=evidence;this.audits=audits;this.quotations=quotations;this.customers=customers;this.customerWorkshops=customerWorkshops;this.vehicles=vehicles;this.workshops=workshops;this.users=users;this.guard=guard;}

 @Transactional public RepairOrderDtos.Result create(RepairOrderDtos.Create input,String authorization){
  guard.authorizeOrderReception(authorization); requireWorkshop(input.workshopId());
  Customer customer=customers.findById(input.customerId()).orElseThrow(()->notFound("Cliente no encontrado."));
  if(!customerWorkshops.existsByCustomerIdAndWorkshopId(customer.getId(),input.workshopId())) throw badRequest("El cliente no pertenece al taller seleccionado.");
  Vehicle vehicle=vehicles.findByIdAndWorkshopId(input.vehicleId(),input.workshopId()).orElseThrow(()->notFound("Vehículo no encontrado en el taller."));
  if(!vehicle.getCustomer().getId().equals(customer.getId())) throw badRequest("El vehículo no pertenece al cliente seleccionado.");
  if(vehicle.getEstatus()!=VehicleStatus.ACTIVO) throw new ResponseStatusException(HttpStatus.CONFLICT,"No se puede recibir un vehículo desactivado.");
  String actor=guard.authenticatedEmail(authorization); RepairOrder order=orders.save(new RepairOrder(input.workshopId(),customer,vehicle,nextFolio(),input));
  audit(order,"CREACION",actor,"Recepción registrada."); if(input.evidence()!=null) for(RepairOrderDtos.EvidenceInput item:input.evidence()) addEvidence(order,item.image(),actor);
  return new RepairOrderDtos.Result(order.getId(),order.getFolio(),"Orden de reparación registrada correctamente.");
 }
 @Transactional(readOnly=true) public RepairOrderDtos.PageResult list(Long workshopId,int page,int size,RepairOrderStatus status,String authorization){
  guard.authorizeOrderConsultation(authorization); requireWorkshop(workshopId); validatePage(page,size); User actor=guard.authenticatedUser(authorization);
  Page<RepairOrder> result=actor.getRole()==Role.MECANICO?orders.findAssignedPage(workshopId,actor.getId(),status,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"receivedAt","id"))):orders.findPage(workshopId,status,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"receivedAt","id")));
  return new RepairOrderDtos.PageResult(result.getContent().stream().map(this::item).toList(),result.getTotalElements(),result.getTotalPages(),result.getNumber(),result.getSize());
 }
 @Transactional(readOnly=true) public RepairOrderDtos.Detail detail(Long id,Long workshopId,String authorization){guard.authorizeOrderConsultation(authorization);RepairOrder order=requireOrder(id,workshopId);assertReadable(order,guard.authenticatedUser(authorization));return detailOf(order);}
 @Transactional public RepairOrderDtos.Result updateReception(Long id,Long workshopId,RepairOrderDtos.Reception input,String authorization){
  guard.authorizeOrderReception(authorization); RepairOrder order=requireOrder(id,workshopId); assertMutable(order); order.applyReception(input); audit(order,"CORRECCION_RECEPCION",guard.authenticatedEmail(authorization),"Datos de recepción corregidos.");return result(order,"Datos de recepción actualizados.");
 }
 @Transactional public RepairOrderDtos.Result addEvidence(Long id,Long workshopId,RepairOrderDtos.EvidenceInput input,String authorization){guard.authorizeOrderReception(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);addEvidence(order,input.image(),guard.authenticatedEmail(authorization));return result(order,"Evidencia adjuntada correctamente.");}
 @Transactional(readOnly=true) public List<RepairOrderDtos.AssigneeInfo> assignees(Long workshopId,String authorization){guard.authorizeOrderAdvisor(authorization);requireWorkshop(workshopId);return users.findByRoleAndActivoTrue(Role.MECANICO).stream().map(user->new RepairOrderDtos.AssigneeInfo(user.getId(),user.getNombre(),user.getRole().name())).toList();}
 @Transactional public RepairOrderDtos.Result assign(Long id,Long workshopId,RepairOrderDtos.Assign input,String authorization){
  guard.authorizeOrderAdvisor(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);User technician=users.findById(input.assigneeId()).orElseThrow(()->notFound("Responsable no encontrado."));if(!technician.isActivo()||technician.getRole()!=Role.MECANICO)throw badRequest("El responsable debe ser un mecánico activo.");order.assign(technician);audit(order,"ASIGNACION",guard.authenticatedEmail(authorization),"Responsable asignado: "+technician.getNombre()+".");return result(order,"Responsable asignado correctamente.");
 }
 @Transactional public RepairOrderDtos.Result sendToDiagnosis(Long id,Long workshopId,String authorization){
  guard.authorizeOrderAdvisor(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);if(order.getAssignee()==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"Asigna un responsable antes de entregar a diagnóstico.");if(order.getEstatus()==RepairOrderStatus.EN_DIAGNOSTICO)throw new ResponseStatusException(HttpStatus.CONFLICT,"La orden ya fue entregada a diagnóstico.");order.sendToDiagnosis();audit(order,"ENTREGA_DIAGNOSTICO",guard.authenticatedEmail(authorization),"Orden entregada al área de diagnóstico.");return result(order,"Orden entregada a diagnóstico.");
 }
 @Transactional public RepairOrderDtos.Result quote(Long id,Long workshopId,RepairOrderDtos.QuotationInput input,String authorization){
  guard.authorizeQuotationOperator(authorization);RepairOrder order=requireOrder(id,workshopId);assertReadable(order,guard.authenticatedUser(authorization));assertMutable(order);if(order.getEstatus()!=RepairOrderStatus.EN_DIAGNOSTICO)throw new ResponseStatusException(HttpStatus.CONFLICT,"La cotización sólo se registra después de entregar la orden a diagnóstico.");Quotation quotation=quotations.save(new Quotation(order,input,guard.authenticatedEmail(authorization)));audit(order,"COTIZACION",guard.authenticatedEmail(authorization),"Cotización #"+quotation.getId()+" registrada por un total de "+quotation.getTotal()+".");return result(order,"Cotización registrada correctamente.");
 }
 @Transactional public RepairOrderDtos.Result cancel(Long id,Long workshopId,RepairOrderDtos.Cancel input,String authorization){guard.authorizeOrderAdministrator(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);order.cancel(input.reason());audit(order,"CANCELACION",guard.authenticatedEmail(authorization),"Motivo: "+input.reason().trim());return result(order,"Orden cancelada; el historial fue preservado.");}
 @Transactional(readOnly=true) public byte[] quotationPdf(Long id,Long workshopId,String authorization){guard.authorizeQuotationOperator(authorization);RepairOrder order=requireOrder(id,workshopId);assertReadable(order,guard.authenticatedUser(authorization));Quotation quote=quotations.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream().findFirst().orElseThrow(()->notFound("La orden no tiene una cotización."));return pdf(order,quote);}

 private void addEvidence(RepairOrder order,String image,String actor){if(!image.matches("^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=\\r\\n]+$"))throw badRequest("La evidencia debe ser una imagen JPG, PNG o WEBP codificada en base64.");if(image.length()>4_200_000)throw badRequest("La evidencia excede el límite de 3 MiB.");evidence.save(new OrderEvidence(order,image,actor));audit(order,"EVIDENCIA",actor,"Imagen de recepción adjuntada.");}
 private RepairOrder requireOrder(Long id,Long workshopId){requireWorkshop(workshopId);return orders.findByIdAndWorkshopId(id,workshopId).orElseThrow(()->notFound("Orden de reparación no encontrada."));}
 private void requireWorkshop(Long id){if(!workshops.existsById(id))throw notFound("Taller no encontrado.");}
 private void assertMutable(RepairOrder order){if(order.getEstatus()==RepairOrderStatus.CANCELADA)throw new ResponseStatusException(HttpStatus.CONFLICT,"La orden está cancelada y su historial no puede modificarse.");}
 private void assertReadable(RepairOrder order,User actor){if(actor.getRole()==Role.MECANICO&&(order.getAssignee()==null||!order.getAssignee().getId().equals(actor.getId())))throw new org.springframework.security.access.AccessDeniedException("Sólo puedes consultar tus órdenes asignadas.");}
 private void validatePage(int page,int size){if(page<0||size<1||size>25)throw badRequest("La página debe ser válida y el máximo es 25 registros.");}
 private String nextFolio(){String folio;do{folio="OR-"+LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE)+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();}while(orders.existsByFolio(folio));return folio;}
 private void audit(RepairOrder order,String action,String actor,String detail){audits.save(new OrderAudit(order,action,actor,detail));}
 private RepairOrderDtos.Result result(RepairOrder order,String message){return new RepairOrderDtos.Result(order.getId(),order.getFolio(),message);}
 private RepairOrderDtos.Item item(RepairOrder o){return new RepairOrderDtos.Item(o.getId(),o.getFolio(),o.getEstatus(),o.getReceivedAt(),o.getCustomer().getNombreCompleto(),o.getVehicle().getPlaca(),o.getVehicle().getMarca()+" "+o.getVehicle().getModelo(),o.getAssignee()==null?null:o.getAssignee().getNombre(),o.getAssignee()==null?null:o.getAssignee().getId(),o.getComplaint());}
 private RepairOrderDtos.Detail detailOf(RepairOrder o){
  List<RepairOrderDtos.Evidence> images=evidence.findByOrderIdOrderByCreatedAtAsc(o.getId()).stream().map(x->new RepairOrderDtos.Evidence(x.getId(),x.getImage(),x.getCreatedAt(),x.getActorEmail())).toList();
  List<RepairOrderDtos.Audit> history=audits.findByOrderIdOrderByFechaAsc(o.getId()).stream().map(x->new RepairOrderDtos.Audit(x.getId(),x.getAccion(),x.getActorEmail(),x.getDetalle(),x.getFecha())).toList();
  List<RepairOrderDtos.QuotationView> quoteViews=quotations.findByOrderIdOrderByCreatedAtDesc(o.getId()).stream().map(this::quoteView).toList(); User assignee=o.getAssignee();
  return new RepairOrderDtos.Detail(o.getId(),o.getFolio(),o.getEstatus(),o.getReceivedAt(),o.getWorkshopId(),new RepairOrderDtos.CustomerInfo(o.getCustomer().getId(),o.getCustomer().getNombreCompleto(),o.getCustomer().getTelefonoPersonal(),o.getCustomer().getEmail()),new RepairOrderDtos.VehicleInfo(o.getVehicle().getId(),o.getVehicle().getPlaca(),o.getVehicle().getMarca(),o.getVehicle().getModelo(),o.getVehicle().getAnio(),o.getVehicle().getColor()),o.getOdometer(),o.getFuelLevel(),o.getComplaint(),o.getReceptionNotes(),assignee==null?null:new RepairOrderDtos.AssigneeInfo(assignee.getId(),assignee.getNombre(),assignee.getRole().name()),o.getSentToDiagnosisAt(),o.getCancellationReason(),images,history,quoteViews);
 }
 private RepairOrderDtos.QuotationView quoteView(Quotation q){return new RepairOrderDtos.QuotationView(q.getId(),q.getCreatedAt(),q.getTechnicalDiagnosis(),q.getItems().stream().map(line->new RepairOrderDtos.QuotationLineView(line.getTipo(),line.getConcepto(),line.getCantidad(),line.getPrecioUnitario(),line.getImporte())).toList(),q.getSubtotal(),q.getIva(),q.getTotal(),q.getObservaciones());}
 private byte[] pdf(RepairOrder order,Quotation quote){
  List<String> lines=new ArrayList<>(List.of("COTIZACION", "Folio de orden: "+order.getFolio(), "Cliente: "+order.getCustomer().getNombreCompleto(), "Vehiculo: "+order.getVehicle().getMarca()+" "+order.getVehicle().getModelo()+" / "+order.getVehicle().getPlaca(), "", "FALLA REPORTADA: "+order.getComplaint(), "DIAGNOSTICO TECNICO: "+quote.getTechnicalDiagnosis(), "", "DESGLOSE:"));
  for(QuotationItem item:quote.getItems())lines.add(item.getTipo()+" - "+item.getConcepto()+" | "+item.getCantidad()+" x $"+item.getPrecioUnitario()+" = $"+item.getImporte());
  lines.add("");lines.add("Subtotal: $"+quote.getSubtotal());lines.add("IVA (16%): $"+quote.getIva());lines.add("TOTAL: $"+quote.getTotal());if(quote.getObservaciones()!=null)lines.add("Notas: "+quote.getObservaciones());
  StringBuilder content=new StringBuilder("BT /F1 11 Tf 50 760 Td 14 TL ");for(String line:lines)content.append('(').append(pdfText(line)).append(") Tj T* ");content.append("ET");String body=content.toString();List<String> objects=List.of("<< /Type /Catalog /Pages 2 0 R >>","<< /Type /Pages /Kids [3 0 R] /Count 1 >>","<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>","<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>","<< /Length "+body.getBytes(StandardCharsets.US_ASCII).length+" >>\\nstream\\n"+body+"\\nendstream");StringBuilder out=new StringBuilder("%PDF-1.4\\n");List<Integer> offsets=new ArrayList<>();for(int i=0;i<objects.size();i++){offsets.add(out.length());out.append(i+1).append(" 0 obj\\n").append(objects.get(i)).append("\\nendobj\\n");}int xref=out.length();out.append("xref\\n0 ").append(objects.size()+1).append("\\n0000000000 65535 f \\n");for(int offset:offsets)out.append(String.format(Locale.ROOT,"%010d 00000 n \\n",offset));out.append("trailer << /Size ").append(objects.size()+1).append(" /Root 1 0 R >>\\nstartxref\\n").append(xref).append("\\n%%EOF");return out.toString().getBytes(StandardCharsets.US_ASCII);
 }
 private String pdfText(String value){return Normalizer.normalize(value,Normalizer.Form.NFD).replaceAll("\\p{M}","").replace("\\","\\\\").replace("(","\\(").replace(")","\\)").replaceAll("[^\\x20-\\x7E]","?");}
 private ResponseStatusException notFound(String message){return new ResponseStatusException(HttpStatus.NOT_FOUND,message);} private ResponseStatusException badRequest(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
