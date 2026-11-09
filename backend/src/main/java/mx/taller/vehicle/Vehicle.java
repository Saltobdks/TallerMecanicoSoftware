package mx.taller.vehicle;

import jakarta.persistence.*;
import mx.taller.customer.Customer;

/** Vehículo registrado para un cliente dentro de un taller. */
@Entity
@Table(name="vehiculos", indexes={
  @Index(name="idx_vehiculo_taller_placa", columnList="taller_id,placa", unique=true),
  @Index(name="idx_vehiculo_cliente", columnList="cliente_id")
})
public class Vehicle {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="cliente_id", nullable=false) private Customer customer;
  @Column(name="taller_id", nullable=false) private Long workshopId;
  @Column(nullable=false,length=10) private String placa;
  @Column(unique=true,length=17) private String vin;
  @Column(nullable=false,length=60) private String marca;
  @Column(nullable=false,length=80) private String modelo;
  @Column(nullable=false) private Integer anio;
  @Column(length=40) private String color;
  @Enumerated(EnumType.STRING) @Column(nullable=false,length=12,columnDefinition="varchar(12) default 'ACTIVO'") private VehicleStatus estatus=VehicleStatus.ACTIVO;
  protected Vehicle() {}
  Vehicle(Customer customer, VehicleDtos.Create input) { this.customer=customer; apply(input); }
  void apply(VehicleDtos.Create input) { workshopId=input.workshopId(); placa=input.placa().trim().toUpperCase(); vin=blank(input.vin()); if(vin!=null) vin=vin.toUpperCase(); marca=input.marca().trim(); modelo=input.modelo().trim(); anio=input.anio(); color=blank(input.color()); }
  void apply(VehicleDtos.Update input) { placa=input.placa().trim().toUpperCase(); vin=blank(input.vin()); if(vin!=null) vin=vin.toUpperCase(); marca=input.marca().trim(); modelo=input.modelo().trim(); anio=input.anio(); color=blank(input.color()); }
  void setActive(boolean active) { estatus=active?VehicleStatus.ACTIVO:VehicleStatus.DESACTIVADO; }
  String auditSnapshot() { return "clienteId="+customer.getId()+";tallerId="+workshopId+";placa="+placa+";vin="+(vin==null?"":vin)+";marca="+marca+";modelo="+modelo+";anio="+anio+";color="+(color==null?"":color)+";estatus="+estatus; }
  public Long getId(){return id;} public Customer getCustomer(){return customer;} public Long getWorkshopId(){return workshopId;} public String getPlaca(){return placa;} public String getVin(){return vin;} public String getMarca(){return marca;} public String getModelo(){return modelo;} public Integer getAnio(){return anio;} public String getColor(){return color;} public VehicleStatus getEstatus(){return estatus;}
  private String blank(String value){return value==null||value.isBlank()?null:value.trim();}
}
