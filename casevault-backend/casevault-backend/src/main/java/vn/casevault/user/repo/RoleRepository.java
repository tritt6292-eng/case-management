package vn.casevault.user.repo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;
import vn.casevault.user.domain.Role;

public interface RoleRepository extends Repository<Role, Long> {

    List<Role> findByIdIn(Collection<Long> ids);

    Optional<Role> findByName(String name);
}
