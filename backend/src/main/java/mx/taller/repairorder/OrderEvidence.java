package mx.taller.repairorder;

import java.time.Instant;
import jakarta.persistence.*;

@Entity @Table(name="orden_evidencias",indexes=@Index(name="idx_evidencia_orden",columnList="orden_id"))
public class OrderEvidence {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="orden_id",nullable=false) private RepairOrder order;
  @Lob @Column(name="imagen",nullable=false,columnDefinition="MEDIUMTEXT") private String image;
  @Column(name="creada_en",nullable=false,updatable=false) private Instant createdAt=Instant.now();
  @Column(name="creada_por",nullable=false,length=180) private String actorEmail;
  protected OrderEvidence(){} OrderEvidence(RepairOrder order,String image,String actorEmail){this.order=order;this.image=image;this.actorEmail=actorEmail;}
  public Long getId(){return id;} public String getImage(){return image;} public Instant getCreatedAt(){return createdAt;} public String getActorEmail(){return actorEmail;}
}
