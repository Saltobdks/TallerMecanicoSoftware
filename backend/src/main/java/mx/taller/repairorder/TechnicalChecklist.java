package mx.taller.repairorder;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity @Table(name="checklists_tecnicos", indexes=@Index(name="idx_checklist_orden",columnList="orden_id"))
public class TechnicalChecklist {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="orden_id",nullable=false) private RepairOrder order;
 @Column(name="creado_en",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 @Column(name="creado_por",nullable=false,length=180) private String actorEmail;
 @Column(nullable=false) private boolean completed;
 @OneToMany(mappedBy="checklist",cascade=CascadeType.ALL,orphanRemoval=true) private List<TechnicalChecklistItem> items=new ArrayList<>();
 protected TechnicalChecklist(){} TechnicalChecklist(RepairOrder order,String actor){this.order=order;actorEmail=actor;}
 void replace(List<RepairOrderDtos.ChecklistLine> lines){items.clear();for(var line:lines)items.add(new TechnicalChecklistItem(this,line));completed=lines.size()==RepairOrderDtos.CHECKPOINTS.size()&&lines.stream().allMatch(x->!x.finding().isBlank());}
 public Long getId(){return id;} public Instant getCreatedAt(){return createdAt;} public String getActorEmail(){return actorEmail;} public boolean isCompleted(){return completed;} public List<TechnicalChecklistItem> getItems(){return items;}
}
