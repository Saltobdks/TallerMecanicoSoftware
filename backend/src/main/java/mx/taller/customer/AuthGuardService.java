package mx.taller.customer;

import org.springframework.security.access.AccessDeniedException;
import mx.taller.security.JwtService;
import mx.taller.user.User;
import mx.taller.user.Role;
import mx.taller.user.UserRepository;
import org.springframework.stereotype.Service;

/** Aplica en el dominio la precondición de que sólo Administrador o Secretaria den de alta clientes. */
@Service
public class AuthGuardService {
  private final JwtService jwt; private final UserRepository users;
  public AuthGuardService(JwtService jwt, UserRepository users){ this.jwt=jwt; this.users=users; }
  public void authorizeBearer(String authorization) {
    if (authorization == null || !authorization.startsWith("Bearer ")) throw new AccessDeniedException("Debes iniciar sesión.");
    try {
      User user = users.findByEmail(jwt.subject(authorization.substring(7))).orElseThrow();
      boolean authorized = user.isActivo() && (user.getRole().name().equals("SUPERADMIN") || user.getRole().name().equals("ADMINISTRADOR") || user.getRole().name().equals("GERENTE") || user.getRole().name().equals("SECRETARIA"));
      if (!authorized) throw new AccessDeniedException("No tienes permiso para registrar clientes.");
    } catch (AccessDeniedException error) { throw error; } catch (Exception error) { throw new AccessDeniedException("Token inválido."); }
  }
  /** Sólo superadministradores y administradores pueden crear o editar talleres. */
  public void authorizeAdministrator(String authorization) {
    User user = authenticatedUser(authorization);
    if (user.getRole().name().equals("SUPERADMIN") || user.getRole().name().equals("ADMINISTRADOR") || user.getRole().name().equals("GERENTE")) return;
    throw new AccessDeniedException("No tienes permiso para administrar talleres.");
  }
  /** Secretaría puede operar la cartera de clientes, nunca los talleres. */
  public void authorizeClientOperator(String authorization) {
    User user=authenticatedUser(authorization); String role=user.getRole().name();
    if (role.equals("SUPERADMIN") || role.equals("ADMINISTRADOR") || role.equals("GERENTE") || role.equals("SECRETARIA")) return;
    throw new AccessDeniedException("No tienes permiso para administrar clientes.");
  }
  public void authorizeSuperadmin(String authorization) {
    if (authenticatedUser(authorization).getRole().name().equals("SUPERADMIN")) return;
    throw new AccessDeniedException("Sólo Superadmin puede administrar usuarios.");
  }
  public String authenticatedEmail(String authorization) { return authenticatedUser(authorization).getEmail(); }
  public User authenticatedUser(String authorization) {
    if (authorization == null || !authorization.startsWith("Bearer ")) throw new AccessDeniedException("Debes iniciar sesión.");
    try {
      User user=users.findByEmail(jwt.subject(authorization.substring(7))).orElseThrow();
      if (!user.isActivo()) throw new AccessDeniedException("Tu cuenta está inactiva.");
      return user;
    } catch (AccessDeniedException error) { throw error; }
    catch (Exception error) { throw new AccessDeniedException("Token inválido."); }
  }
  public void authorizeOrderReception(String authorization) { requireRole(authenticatedUser(authorization), "No tienes permiso para operar la recepción.", Role.SUPERADMIN,Role.ADMINISTRADOR,Role.GERENTE,Role.ASESOR_SERVICIO,Role.SECRETARIA); }
  public void authorizeOrderConsultation(String authorization) { requireRole(authenticatedUser(authorization), "No tienes permiso para consultar órdenes.", Role.SUPERADMIN,Role.ADMINISTRADOR,Role.GERENTE,Role.ASESOR_SERVICIO,Role.SECRETARIA,Role.MECANICO); }
  public void authorizeOrderAdvisor(String authorization) { requireRole(authenticatedUser(authorization), "No tienes permiso para asignar u ordenar el diagnóstico.", Role.SUPERADMIN,Role.ADMINISTRADOR,Role.GERENTE,Role.ASESOR_SERVICIO); }
  public void authorizeOrderAdministrator(String authorization) { requireRole(authenticatedUser(authorization), "Sólo administración puede cancelar una orden.", Role.SUPERADMIN,Role.ADMINISTRADOR); }
  public void authorizeQuotationOperator(String authorization) { requireRole(authenticatedUser(authorization), "No tienes permiso para registrar una cotización.", Role.SUPERADMIN,Role.ADMINISTRADOR,Role.GERENTE,Role.ASESOR_SERVICIO,Role.SECRETARIA,Role.MECANICO); }
  private void requireRole(User user,String message,Role... allowed) { for(Role role:allowed) if(user.getRole()==role) return; throw new AccessDeniedException(message); }
  /** Roles que pueden consultar talleres para asociar un cliente. */
  public void authorizeCustomerManager(String authorization) { authenticatedUser(authorization); }
}
