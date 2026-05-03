package bigleagues.users;

import java.util.ArrayList;
import java.util.List;

public class Permissions {
  public enum Role {
    ADMIN,
    GRANT_ADMIN,
    LIST_LEAGUES,
    JOIN_LEAGUE,
    CREATE_LEAGUE,
    DELETE_UNOWNED_LEAGUE,
    MODIFY_LEAGUE,
  }

  private List<Role> perms;

  public Permissions(List<Role> perms) {
    this.perms = perms;
  }

  public Permissions(long bit) {
    this.perms = new ArrayList<>();
    Role[] allRoles = Role.values();

    for (int i = 0; i < allRoles.length; i++) {
      if ((bit & (1L << i)) != 0) {
        this.perms.add(allRoles[i]);
      }
    }
  }

  public long toBits() {
    long bitmask = 0L;

    for (Role p : this.perms) {
      bitmask |= (1L << p.ordinal());
    }

    return bitmask;
  }

  public static Permissions requires(Role... perms) {
    List<Role> ps = new ArrayList<>();

    for (Role p : perms) {
      ps.add(p);
    }

    return new Permissions(ps);
  }

  public static boolean check_or(Long perms, Permissions... ps) {
    return (perms & (1L << Role.ADMIN.ordinal())) != 0
        || java.util.Arrays.stream(ps).anyMatch(p -> (p.toBits() & perms) != 0);
  }
}
