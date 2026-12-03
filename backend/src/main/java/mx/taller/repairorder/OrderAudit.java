package mx.taller.repairorder;

import java.time.Instant;
import jakarta.persistence.*;

@Entity @Table(name="orden_auditoria",indexes=@Index(name="idx_auditoria_orden_fecha",columnList="orden_id,fecha"))
public class OrderAudit {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="orden_id",nullable=false) private RepairOrder order;
 @Column(nullable=false,length=40) private String accion;
 @Column(name="actor_email",nullable=false,length=180) private String actorEmail;
 @Column(length=1800) private String detalle;
 @Column(nullable=false,updatable=false) private Instant fecha=Instant.now();
 protected OrderAudit(){} OrderAudit(RepairOrder order,String action,String actor,String detail){this.order=order;accion=action;actorEmail=actor;detalle=detail;}
 public Long getId(){return id;} public String getAccion(){return accion;} public String getActorEmail(){return actorEmail;} public String getDetalle(){return detalle;} public Instant getFecha(){return fecha;}
}
