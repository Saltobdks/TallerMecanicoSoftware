package mx.taller.auth;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.security.SecureRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import mx.taller.security.JwtService;
import mx.taller.user.User;
import mx.taller.user.UserRepository;

@RestController @RequestMapping("/api/auth")
public class AuthController {
  private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt; private final LoginChallengeRepository challenges; private final boolean exposeLocalCode; private final SecureRandom random=new SecureRandom();
  public AuthController(UserRepository u, PasswordEncoder e, JwtService j,LoginChallengeRepository challenges,@Value("${app.local-mail-expose-code:true}") boolean exposeLocalCode) { users=u; encoder=e; jwt=j; this.challenges=challenges;this.exposeLocalCode=exposeLocalCode; }
  @PostMapping("/register") public ResponseEntity<?> register(@Valid @RequestBody AuthDtos.Register r) {
    if(users.findByEmail(r.email().toLowerCase()).isPresent()) return ResponseEntity.status(409).body(Map.of("message","El correo ya está registrado."));
    User u=new User(); u.setNombre(r.nombre()); u.setEmail(r.email()); u.setPassword(encoder.encode(r.password())); users.save(u); return ResponseEntity.status(201).body(response(u));
  }
  @PostMapping("/login") public ResponseEntity<?> login(@Valid @RequestBody AuthDtos.Login r) {
    String identifier=r.email().trim().toLowerCase(); User u=(identifier.contains("@") ? users.findByEmail(identifier) : users.findByUsername(identifier)).orElse(null);
    if(u==null || !u.isActivo() || !encoder.matches(r.password(),u.getPassword())) return ResponseEntity.status(401).body(Map.of("message","Usuario/correo o contraseña incorrectos."));
    String code=String.format("%06d",random.nextInt(1_000_000)); String challengeId=UUID.randomUUID().toString();challenges.save(new LoginChallenge(challengeId,u.getEmail(),encoder.encode(code)));
    return ResponseEntity.ok(new AuthDtos.ChallengeResponse(challengeId,"Enviamos un código de seis dígitos al correo asociado. En desarrollo se muestra abajo.",exposeLocalCode?code:null));
  }
  @PostMapping("/login/verify") public ResponseEntity<?> verify(@Valid @RequestBody AuthDtos.VerifyLogin request){LoginChallenge challenge=challenges.findById(request.challengeId()).orElse(null);if(challenge==null||!challenge.canUse())return ResponseEntity.status(401).body(Map.of("message","El código expiró, fue usado o excedió los intentos."));if(!encoder.matches(request.code(),challenge.getCodeHash())){challenge.fail();challenges.save(challenge);return ResponseEntity.status(401).body(Map.of("message","Código de verificación incorrecto."));}User user=users.findByEmail(challenge.getEmail()).orElse(null);if(user==null||!user.isActivo())return ResponseEntity.status(401).body(Map.of("message","La cuenta ya no está disponible."));challenge.use();challenges.save(challenge);return ResponseEntity.ok(response(user));}
  @PostMapping("/password/forgot") public Map<String,String> forgot(@Valid @RequestBody AuthDtos.ResetRequest r) {
    users.findByEmail(r.email().toLowerCase()).ifPresent(u->{ u.setResetToken(UUID.randomUUID().toString()); u.setResetExpiresAt(Instant.now().plusSeconds(900)); users.save(u); });
    return Map.of("message","Si existe una cuenta, recibirá instrucciones para restablecer la contraseña.");
  }
  private AuthDtos.AuthResponse response(User u) { return new AuthDtos.AuthResponse(jwt.create(u),u.getNombre(),u.getEmail(),u.getRole()); }
}
