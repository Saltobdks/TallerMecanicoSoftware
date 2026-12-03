package mx.taller.repairorder;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="correos_locales",indexes=@Index(name="idx_correo_orden_fecha",columnList="orden_id,creado_en"))
public class LocalMail {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="orden_id",nullable=false) private RepairOrder order;
 @Column(name="destinatario",nullable=false,length=180) private String recipient;
 @Column(nullable=false,length=180) private String subject;
 @Column(nullable=false,length=3000) private String body;
 @Column(name="adjuntos",length=250) private String attachments;
 @Column(name="creado_en",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected LocalMail(){} LocalMail(RepairOrder order,String recipient,String subject,String body,String attachments){this.order=order;this.recipient=recipient;this.subject=subject;this.body=body;this.attachments=attachments;}
 public Long getId(){return id;} public String getRecipient(){return recipient;} public String getSubject(){return subject;} public String getBody(){return body;} public String getAttachments(){return attachments;} public Instant getCreatedAt(){return createdAt;}
}
