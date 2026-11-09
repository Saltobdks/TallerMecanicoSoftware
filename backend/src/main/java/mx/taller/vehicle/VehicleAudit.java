package mx.taller.vehicle;

import java.time.Instant;
import jakarta.persistence.*;

/** Registro inmutable de cambios administrativos sobre la ficha de un vehículo. */
@Entity
@Table(name="vehiculo_auditoria", indexes=@Index(name="idx_auditoria_vehiculo_fecha", columnList="vehiculo_id,fecha"))
public class VehicleAudit {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="vehiculo_id", nullable=false) private Long vehicleId;
  @Column(nullable=false, length=32) private String accion;
  @Column(name="actor_email", nullable=false, length=180) private String actorEmail;
  @Lob @Column(name="estado_anterior") private String previousState;
  @Lob @Column(name="estado_nuevo", nullable=false) private String currentState;
  @Column(name="fecha", nullable=false, updatable=false) private Instant occurredAt;
  protected VehicleAudit() {}
  VehicleAudit(Long vehicleId, String action, String actorEmail, String previousState, String currentState) {
    this.vehicleId=vehicleId; this.accion=action; this.actorEmail=actorEmail;
    this.previousState=previousState; this.currentState=currentState; this.occurredAt=Instant.now();
  }
}
