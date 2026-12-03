package mx.taller.repairorder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import jakarta.persistence.*;

@Entity @Table(name="cotizaciones",indexes=@Index(name="idx_cotizacion_orden",columnList="orden_id"))
public class Quotation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="orden_id",nullable=false) private RepairOrder order;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal subtotal;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal iva;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal total;
 @Column(length=1000) private String observaciones;
 @Column(name="diagnostico_tecnico",length=1500) private String technicalDiagnosis;
 @Column(name="creada_en",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 @Column(name="creada_por",nullable=false,length=180) private String actorEmail;
 @Column(nullable=false) private Integer version;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private QuotationDecision decision=QuotationDecision.PENDIENTE;
 @Column(name="canal_decision",length=40) private String decisionChannel;
 @Column(name="nota_decision",length=1000) private String decisionNote;
 @Column(name="decidida_en") private Instant decidedAt;
 @OneToMany(mappedBy="quotation",cascade=CascadeType.ALL,orphanRemoval=true) private List<QuotationItem> items=new ArrayList<>();
 protected Quotation(){} Quotation(RepairOrder order,RepairOrderDtos.QuotationInput input,String actor,int version){this.order=order;actorEmail=actor;this.version=version;apply(input);}
 void apply(RepairOrderDtos.QuotationInput input){items.clear(); for(RepairOrderDtos.QuotationLine line:input.items())items.add(new QuotationItem(this,line));technicalDiagnosis=input.technicalDiagnosis().trim();observaciones=blank(input.notes());subtotal=items.stream().map(QuotationItem::getImporte).reduce(BigDecimal.ZERO,BigDecimal::add);iva=subtotal.multiply(new BigDecimal("0.16")).setScale(2,java.math.RoundingMode.HALF_UP);total=subtotal.add(iva);}
 void decide(RepairOrderDtos.QuotationDecisionInput input){if(getDecision()!=QuotationDecision.PENDIENTE)throw new IllegalStateException("La versión ya tiene una decisión.");decision=input.decision();decisionChannel=input.channel().trim();decisionNote=blank(input.note());decidedAt=Instant.now();}
 public Long getId(){return id;} public BigDecimal getSubtotal(){return subtotal;} public BigDecimal getIva(){return iva;} public BigDecimal getTotal(){return total;} public String getObservaciones(){return observaciones;} public String getTechnicalDiagnosis(){return technicalDiagnosis;} public Instant getCreatedAt(){return createdAt;} public List<QuotationItem> getItems(){return items;} public Integer getVersion(){return version==null?1:version;} public QuotationDecision getDecision(){return decision==null?QuotationDecision.PENDIENTE:decision;} public String getDecisionChannel(){return decisionChannel;} public String getDecisionNote(){return decisionNote;} public Instant getDecidedAt(){return decidedAt;}
 private String blank(String value){return value==null||value.isBlank()?null:value.trim();}
}
