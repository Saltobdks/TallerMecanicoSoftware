package mx.taller.auth;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="retos_acceso_2fa",indexes=@Index(name="idx_reto_email",columnList="email"))
public class LoginChallenge {
 @Id private String id;
 @Column(nullable=false,length=180) private String email;
 @Column(name="codigo_hash",nullable=false,length=100) private String codeHash;
 @Column(name="vence_en",nullable=false) private Instant expiresAt;
 @Column(nullable=false) private int attempts;
 @Column(name="usado_en") private Instant usedAt;
 protected LoginChallenge(){} LoginChallenge(String id,String email,String hash){this.id=id;this.email=email;codeHash=hash;expiresAt=Instant.now().plusSeconds(600);}
 boolean canUse(){return usedAt==null&&attempts<5&&Instant.now().isBefore(expiresAt);} void fail(){attempts++;} void use(){usedAt=Instant.now();}
 public String getEmail(){return email;} public String getCodeHash(){return codeHash;}
}
