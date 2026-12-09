package vn.casevault.user.repo;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
import vn.casevault.user.domain.User;

/** Khong ke thua JpaRepository: khong co thao tac xoa tai khoan (BR-10, chi khoa). */
public interface UserRepository extends Repository<User, Long> {

    Optional<User> findById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmailIgnoreCase(String email);

    Page<User> findAllBy(Pageable pageable);

    <S extends User> S save(S entity);
}
