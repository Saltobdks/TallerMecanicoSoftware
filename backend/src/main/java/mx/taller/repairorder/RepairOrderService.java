package mx.taller.repairorder;

import java.io.ByteArrayOutputStream;
import java.text.Normalizer;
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
  PDType1Font regular=new PDType1Font(FontName.HELVETICA),bold=new PDType1Font(FontName.HELVETICA_BOLD);
  try(PDDocument document=new PDDocument();ByteArrayOutputStream output=new ByteArrayOutputStream()){
   PDPage page=new PDPage(PDRectangle.LETTER);document.addPage(page);float y=742;
   try(PDPageContentStream stream=new PDPageContentStream(document,page)){
    y=write(stream,"COTIZACIÓN",50,y,bold,18);y-=8;
    y=write(stream,"Folio de orden: "+order.getFolio(),50,y,bold,11);y=write(stream,"Fecha: "+quote.getCreatedAt().atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")),50,y,regular,10);y-=8;
    y=section(stream,"DATOS DEL CLIENTE Y VEHÍCULO",y,bold);y=writeWrapped(stream,"Cliente: "+order.getCustomer().getNombreCompleto(),50,y,regular,10);y=writeWrapped(stream,"Teléfono: "+order.getCustomer().getTelefonoPersonal()+" - Correo: "+order.getCustomer().getEmail(),50,y,regular,10);y=writeWrapped(stream,"Domicilio: "+order.getCustomer().getCalle()+" "+order.getCustomer().getNumero()+", "+order.getCustomer().getColonia()+", "+order.getCustomer().getMunicipio()+", "+order.getCustomer().getEstado()+", C.P. "+order.getCustomer().getCodigoPostal(),50,y,regular,10);y=writeWrapped(stream,"Vehículo: "+order.getVehicle().getMarca()+" "+order.getVehicle().getModelo()+" - Placas: "+order.getVehicle().getPlaca(),50,y,regular,10);y=write(stream,"Kilometraje: "+order.getOdometer()+" km - Combustible: "+(order.getFuelLevel()==null?"No especificado":order.getFuelLevel()),50,y,regular,10);y-=8;
    y=section(stream,"FALLA REPORTADA",y,bold);y=writeWrapped(stream,order.getComplaint(),50,y,regular,10);y-=8;
    y=section(stream,"DIAGNÓSTICO TÉCNICO",y,bold);y=writeWrapped(stream,quote.getTechnicalDiagnosis(),50,y,regular,10);y-=8;
    y=section(stream,"CONCEPTOS COTIZADOS",y,bold);for(QuotationItem item:quote.getItems())y=writeWrapped(stream,item.getTipo()+" - "+item.getConcepto()+" - "+item.getCantidad()+" x $"+item.getPrecioUnitario()+" = $"+item.getImporte(),50,y,regular,10);y-=8;
    y=section(stream,"TOTALES",y,bold);y=write(stream,"Subtotal: $"+quote.getSubtotal(),50,y,regular,10);y=write(stream,"IVA (16%): $"+quote.getIva(),50,y,regular,10);y=write(stream,"TOTAL: $"+quote.getTotal(),50,y,bold,12);if(quote.getObservaciones()!=null&&!quote.getObservaciones().isBlank()){y-=8;y=section(stream,"NOTAS",y,bold);writeWrapped(stream,quote.getObservaciones(),50,y,regular,10);}
   }
   document.save(output);return output.toByteArray();
  }catch(Exception ex){throw new IllegalStateException("No fue posible generar el PDF de la cotización.",ex);}
 }
 private float section(PDPageContentStream stream,String text,float y,PDType1Font font)throws java.io.IOException{stream.setNonStrokingColor(31f/255f,41f/255f,70f/255f);stream.addRect(50,y-16,512,21);stream.fill();stream.beginText();stream.setNonStrokingColor(1f,1f,1f);stream.setFont(font,10);stream.newLineAtOffset(58,y-10);stream.showText(pdfSafe(text));stream.endText();stream.setNonStrokingColor(0f,0f,0f);return y-28;}
 private float write(PDPageContentStream stream,String text,float x,float y,PDType1Font font,float size)throws java.io.IOException{stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(x,y);stream.showText(pdfSafe(text));stream.endText();return y-(size+5);}
 private float writeWrapped(PDPageContentStream stream,String text,float x,float y,PDType1Font font,float size)throws java.io.IOException{StringBuilder line=new StringBuilder();for(String word:pdfSafe(text).replace('\n',' ').split("\\s+")){String candidate=line.isEmpty()?word:line+" "+word;if(font.getStringWidth(candidate)/1000*size>510){y=write(stream,line.toString(),x,y,font,size);line.setLength(0);line.append(word);}else{if(!line.isEmpty())line.append(' ');line.append(word);}}return line.isEmpty()?y:write(stream,line.toString(),x,y,font,size);}
 private String pdfSafe(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[^\\x20-\\x7E]","?");}
 private ResponseStatusException notFound(String message){return new ResponseStatusException(HttpStatus.NOT_FOUND,message);} private ResponseStatusException badRequest(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
