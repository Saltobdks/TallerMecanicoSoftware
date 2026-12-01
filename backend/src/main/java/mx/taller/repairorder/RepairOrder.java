package mx.taller.repairorder;

import java.time.Instant;
import jakarta.persistence.*;
import mx.taller.customer.Customer;
import mx.taller.user.User;
import mx.taller.vehicle.Vehicle;

/** Recepción de un vehículo. Sus vínculos y folio son inmutables para preservar trazabilidad. */
@Entity @Table(name="ordenes_reparacion", indexes={
  @Index(name="idx_orden_taller_fecha",columnList="taller_id,fecha_recepcion"),
  @Index(name="idx_orden_responsable_estado",columnList="responsable_id,estatus")
})
public class RepairOrder {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="taller_id",nullable=false) private Long workshopId;
  @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cliente_id",nullable=false) private Customer customer;
  @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="vehiculo_id",nullable=false) private Vehicle vehicle;
  @Column(nullable=false,unique=true,length=32,updatable=false) private String folio;
  @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private RepairOrderStatus estatus=RepairOrderStatus.RECIBIDA;
  @Column(name="fecha_recepcion",nullable=false,updatable=false) private Instant receivedAt=Instant.now();
  @Column(name="kilometraje") private Integer odometer;
  @Column(name="nivel_combustible",length=24) private String fuelLevel;
  @Column(name="descripcion_falla",nullable=false,length=1500) private String complaint;
  @Column(name="notas_recepcion",length=1500) private String receptionNotes;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="responsable_id") private User assignee;
  @Column(name="fecha_diagnostico") private Instant sentToDiagnosisAt;
  @Column(name="fecha_salida") private Instant completedAt;
  @Column(name="motivo_cancelacion",length=500) private String cancellationReason;
  protected RepairOrder() {}
  RepairOrder(Long workshopId,Customer customer,Vehicle vehicle,String folio,RepairOrderDtos.Create input){this.workshopId=workshopId;this.customer=customer;this.vehicle=vehicle;this.folio=folio;odometer=input.odometer();fuelLevel=blank(input.fuelLevel());complaint=input.complaint().trim();receptionNotes=blank(input.receptionNotes());}
  void applyReception(RepairOrderDtos.Reception input){odometer=input.odometer();fuelLevel=blank(input.fuelLevel());complaint=input.complaint().trim();receptionNotes=blank(input.receptionNotes());}
  void assign(User user){assignee=user;}
  void sendToDiagnosis(){estatus=RepairOrderStatus.EN_DIAGNOSTICO;sentToDiagnosisAt=Instant.now();}
  void complete(){estatus=RepairOrderStatus.TERMINADA;completedAt=Instant.now();}
  void cancel(String reason){estatus=RepairOrderStatus.CANCELADA;cancellationReason=reason.trim();}
  public Long getId(){return id;} public Long getWorkshopId(){return workshopId;} public Customer getCustomer(){return customer;} public Vehicle getVehicle(){return vehicle;} public String getFolio(){return folio;} public RepairOrderStatus getEstatus(){return estatus;} public Instant getReceivedAt(){return receivedAt;} public Integer getOdometer(){return odometer;} public String getFuelLevel(){return fuelLevel;} public String getComplaint(){return complaint;} public String getReceptionNotes(){return receptionNotes;} public User getAssignee(){return assignee;} public Instant getSentToDiagnosisAt(){return sentToDiagnosisAt;} public Instant getCompletedAt(){return completedAt;} public String getCancellationReason(){return cancellationReason;}
  private String blank(String value){return value==null||value.isBlank()?null:value.trim();}
}
