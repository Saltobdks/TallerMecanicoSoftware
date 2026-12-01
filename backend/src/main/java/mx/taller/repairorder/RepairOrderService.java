package mx.taller.repairorder;

import java.io.ByteArrayOutputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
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
 @Transactional public RepairOrderDtos.Result complete(Long id,Long workshopId,String authorization){guard.authorizeOrderAdvisor(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);if(order.getEstatus()!=RepairOrderStatus.EN_DIAGNOSTICO)throw new ResponseStatusException(HttpStatus.CONFLICT,"Sólo se puede finalizar una orden en diagnóstico.");if(quotations.findByOrderIdOrderByCreatedAtDesc(order.getId()).isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Registra una cotización antes de finalizar la orden.");order.complete();audit(order,"FINALIZACION",guard.authenticatedEmail(authorization),"Orden terminada y salida registrada.");return result(order,"Orden finalizada; fecha y hora de salida registradas.");}
 @Transactional public RepairOrderDtos.Result cancel(Long id,Long workshopId,RepairOrderDtos.Cancel input,String authorization){guard.authorizeOrderAdministrator(authorization);RepairOrder order=requireOrder(id,workshopId);assertMutable(order);order.cancel(input.reason());audit(order,"CANCELACION",guard.authenticatedEmail(authorization),"Motivo: "+input.reason().trim());return result(order,"Orden cancelada; el historial fue preservado.");}
 @Transactional(readOnly=true) public byte[] quotationPdf(Long id,Long workshopId,String authorization){guard.authorizeQuotationOperator(authorization);RepairOrder order=requireOrder(id,workshopId);assertReadable(order,guard.authenticatedUser(authorization));Quotation quote=quotations.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream().findFirst().orElseThrow(()->notFound("La orden no tiene una cotización."));return pdf(order,quote);}

 private void addEvidence(RepairOrder order,String image,String actor){if(!image.matches("^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=\\r\\n]+$"))throw badRequest("La evidencia debe ser una imagen JPG, PNG o WEBP codificada en base64.");if(image.length()>4_200_000)throw badRequest("La evidencia excede el límite de 3 MiB.");evidence.save(new OrderEvidence(order,image,actor));audit(order,"EVIDENCIA",actor,"Imagen de recepción adjuntada.");}
 private RepairOrder requireOrder(Long id,Long workshopId){requireWorkshop(workshopId);return orders.findByIdAndWorkshopId(id,workshopId).orElseThrow(()->notFound("Orden de reparación no encontrada."));}
 private void requireWorkshop(Long id){if(!workshops.existsById(id))throw notFound("Taller no encontrado.");}
 private void assertMutable(RepairOrder order){if(order.getEstatus()==RepairOrderStatus.CANCELADA||order.getEstatus()==RepairOrderStatus.TERMINADA)throw new ResponseStatusException(HttpStatus.CONFLICT,"La orden está cerrada y su historial no puede modificarse.");}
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
  return new RepairOrderDtos.Detail(o.getId(),o.getFolio(),o.getEstatus(),o.getReceivedAt(),o.getCompletedAt(),o.getWorkshopId(),new RepairOrderDtos.CustomerInfo(o.getCustomer().getId(),o.getCustomer().getNombreCompleto(),o.getCustomer().getTelefonoPersonal(),o.getCustomer().getEmail()),new RepairOrderDtos.VehicleInfo(o.getVehicle().getId(),o.getVehicle().getPlaca(),o.getVehicle().getMarca(),o.getVehicle().getModelo(),o.getVehicle().getAnio(),o.getVehicle().getColor()),o.getOdometer(),o.getFuelLevel(),o.getComplaint(),o.getReceptionNotes(),assignee==null?null:new RepairOrderDtos.AssigneeInfo(assignee.getId(),assignee.getNombre(),assignee.getRole().name()),o.getSentToDiagnosisAt(),o.getCancellationReason(),images,history,quoteViews);
 }
 private RepairOrderDtos.QuotationView quoteView(Quotation q){return new RepairOrderDtos.QuotationView(q.getId(),q.getCreatedAt(),q.getTechnicalDiagnosis(),q.getItems().stream().map(line->new RepairOrderDtos.QuotationLineView(line.getTipo(),line.getConcepto(),line.getCantidad(),line.getPrecioUnitario(),line.getImporte())).toList(),q.getSubtotal(),q.getIva(),q.getTotal(),q.getObservaciones());}
 private byte[] pdf(RepairOrder order,Quotation quote){
  try(PDDocument document=new PDDocument();ByteArrayOutputStream output=new ByteArrayOutputStream()){
   PDType1Font regular=new PDType1Font(FontName.HELVETICA),bold=new PDType1Font(FontName.HELVETICA_BOLD);
   PDPage page=new PDPage(PDRectangle.LETTER);document.addPage(page);float y=725;
   try(PDPageContentStream stream=new PDPageContentStream(document,page)){
    fill(stream,0.10f,0.15f,0.29f);stream.addRect(0,665,612,127);stream.fill();
    color(stream,1,1,1);text(stream,"MOTORFLOW",50,744,bold,20);text(stream,"COTIZACIÓN DE SERVICIO",50,718,regular,11);text(stream,"Folio: "+order.getFolio(),392,742,bold,10);text(stream,"Emitida: "+quote.getCreatedAt().atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")),392,724,regular,9);
    fill(stream,0.92f,0.95f,0.98f);stream.addRect(50,605,512,42);stream.fill();color(stream,0.10f,0.15f,0.29f);text(stream,"CLIENTE",64,629,bold,9);text(stream,"VEHÍCULO",318,629,bold,9);text(stream,"Nombre: "+order.getCustomer().getNombreCompleto(),64,613,regular,9);text(stream,order.getVehicle().getMarca()+" "+order.getVehicle().getModelo()+" - "+order.getVehicle().getPlaca(),318,613,regular,9);
    y=584;color(stream,0.25f,0.29f,0.38f);y=labelValue(stream,"Teléfono",order.getCustomer().getTelefonoPersonal(),50,y,regular,bold);y=labelValue(stream,"Correo",order.getCustomer().getEmail(),50,y,regular,bold);y=labelValue(stream,"Domicilio",order.getCustomer().getCalle()+" "+order.getCustomer().getNumero()+", "+order.getCustomer().getColonia()+", "+order.getCustomer().getMunicipio()+", "+order.getCustomer().getEstado()+", C.P. "+order.getCustomer().getCodigoPostal(),50,y,regular,bold);y-=8;
    y=heading(stream,"REPORTE TÉCNICO",y,bold);y=paragraph(stream,"Falla reportada: "+order.getComplaint(),50,y,regular,10);y=paragraph(stream,"Diagnóstico: "+quote.getTechnicalDiagnosis(),50,y-3,regular,10);y-=8;
    y=heading(stream,"DETALLE DE LA COTIZACIÓN",y,bold);fill(stream,0.10f,0.15f,0.29f);stream.addRect(50,y-16,512,18);stream.fill();color(stream,1,1,1);text(stream,"TIPO",60,y-10,bold,8);text(stream,"CONCEPTO",140,y-10,bold,8);text(stream,"CANT.",405,y-10,bold,8);text(stream,"IMPORTE",475,y-10,bold,8);y-=27;
    boolean shade=false;for(QuotationItem item:quote.getItems()){if(shade){fill(stream,0.96f,0.97f,0.99f);stream.addRect(50,y-13,512,18);stream.fill();}color(stream,0.18f,0.22f,0.31f);text(stream,item.getTipo().name(),60,y-2,regular,8);text(stream,truncate(item.getConcepto(),42),140,y-2,regular,8);text(stream,item.getCantidad().toPlainString(),410,y-2,regular,8);text(stream,"$"+item.getImporte(),475,y-2,bold,8);y-=19;shade=!shade;}
    y-=5;fill(stream,0.92f,0.95f,0.98f);stream.addRect(355,y-48,207,53);stream.fill();color(stream,0.12f,0.16f,0.27f);text(stream,"Subtotal",370,y-11,regular,9);text(stream,"$"+quote.getSubtotal(),495,y-11,bold,9);text(stream,"IVA (16%)",370,y-25,regular,9);text(stream,"$"+quote.getIva(),495,y-25,bold,9);text(stream,"TOTAL",370,y-41,bold,12);text(stream,"$"+quote.getTotal(),485,y-41,bold,12);
    if(quote.getObservaciones()!=null&&!quote.getObservaciones().isBlank()){y-=65;y=heading(stream,"NOTAS",y,bold);paragraph(stream,quote.getObservaciones(),50,y,regular,9);}
    color(stream,0.43f,0.47f,0.55f);text(stream,"Esta cotización es una estimación sujeta a autorización del cliente.",50,40,regular,8);text(stream,"MotorFlow - Orden de reparación",410,40,regular,8);
   }
   document.save(output);return output.toByteArray();
  }catch(Exception ex){throw new IllegalStateException("No fue posible generar el PDF de la cotización.",ex);}
 }
 private float heading(PDPageContentStream stream,String value,float y,PDType1Font font)throws java.io.IOException{color(stream,0.10f,0.15f,0.29f);text(stream,value,50,y,font,10);return y-18;}
 private float labelValue(PDPageContentStream stream,String label,String value,float x,float y,PDType1Font regular,PDType1Font bold)throws java.io.IOException{text(stream,label.toUpperCase()+":",x,y,bold,8);return paragraph(stream,value,x+68,y,regular,9)-2;}
 private float paragraph(PDPageContentStream stream,String value,float x,float y,PDType1Font font,float size)throws java.io.IOException{StringBuilder line=new StringBuilder();for(String word:pdfSafe(value).replace('\n',' ').split("\\s+")){String candidate=line.isEmpty()?word:line+" "+word;if(font.getStringWidth(candidate)/1000*size>512-x){text(stream,line.toString(),x,y,font,size);y-=size+4;line.setLength(0);line.append(word);}else{if(!line.isEmpty())line.append(' ');line.append(word);}}if(!line.isEmpty()){text(stream,line.toString(),x,y,font,size);y-=size+4;}return y;}
 private void text(PDPageContentStream stream,String value,float x,float y,PDType1Font font,float size)throws java.io.IOException{stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(x,y);stream.showText(pdfSafe(value));stream.endText();}
 private void color(PDPageContentStream stream,float r,float g,float b)throws java.io.IOException{stream.setNonStrokingColor(r,g,b);}
 private void fill(PDPageContentStream stream,float r,float g,float b)throws java.io.IOException{color(stream,r,g,b);}
 private String truncate(String value,int limit){String safe=pdfSafe(value);return safe.length()<=limit?safe:safe.substring(0,limit-3)+"...";}
 private String pdfSafe(String value){return java.text.Normalizer.normalize(value==null?"":value,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[^\\x20-\\x7E]","?");}
 private ResponseStatusException notFound(String message){return new ResponseStatusException(HttpStatus.NOT_FOUND,message);} private ResponseStatusException badRequest(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
