package mx.taller.user;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import mx.taller.customer.AuthGuardService;

@RestController @RequestMapping("/api/users")
public class UserAdminController {
  private final UserRepository users; private final PasswordEncoder encoder; private final AuthGuardService guard;
  public UserAdminController(UserRepository users,PasswordEncoder encoder,AuthGuardService guard){this.users=users;this.encoder=encoder;this.guard=guard;}
  @PostMapping @ResponseStatus(HttpStatus.CREATED)
  public UserDtos.Result create(@Valid @RequestBody UserDtos.Create request,@RequestHeader(value="Authorization",required=false) String authorization){
    guard.authorizeSuperadmin(authorization);
    if(request.role()!=Role.ADMINISTRADOR && request.role()!=Role.GERENTE && request.role()!=Role.ASESOR_SERVICIO && request.role()!=Role.SECRETARIA && request.role()!=Role.MECANICO) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sólo se pueden crear Administradores, Gerentes, Asesores, Secretarías o Mecánicos.");
    if(users.findByEmail(request.email().trim().toLowerCase()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"El correo ya está registrado."); if(users.findByUsername(request.username().trim().toLowerCase()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"El nombre de usuario ya está registrado.");
    User user=new User();user.setNombre(request.nombre());user.setUsername(request.username());user.setEmail(request.email());user.setPassword(encoder.encode(request.password()));user.setRole(request.role());users.save(user);
    return new UserDtos.Result(user.getId(),"Usuario creado correctamente.");
  }
}
