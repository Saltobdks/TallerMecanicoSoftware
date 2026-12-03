package mx.taller.repairorder;
import jakarta.persistence.*;
@Entity @Table(name="checklist_puntos",uniqueConstraints=@UniqueConstraint(name="uk_checklist_punto",columnNames={"checklist_id","punto"}))
public class TechnicalChecklistItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="checklist_id",nullable=false) private TechnicalChecklist checklist;
 @Column(name="punto",nullable=false,length=80) private String checkpoint;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private ChecklistResult result;
 @Column(name="hallazgo",nullable=false,length=1000) private String finding;
 @Column(name="recomendacion",length=1000) private String recommendation;
 @Lob @Column(name="evidencia",columnDefinition="MEDIUMTEXT") private String evidence;
 protected TechnicalChecklistItem(){} TechnicalChecklistItem(TechnicalChecklist checklist,RepairOrderDtos.ChecklistLine input){this.checklist=checklist;checkpoint=input.checkpoint();result=input.result();finding=input.finding().trim();recommendation=blank(input.recommendation());evidence=blank(input.evidence());}
 public String getCheckpoint(){return checkpoint;} public ChecklistResult getResult(){return result;} public String getFinding(){return finding;} public String getRecommendation(){return recommendation;} public String getEvidence(){return evidence;} private String blank(String value){return value==null||value.isBlank()?null:value.trim();}
}
