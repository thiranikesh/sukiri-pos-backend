package lk.acpt.pos.sukiri_pos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRoleAndActiveTrue(Role role);

    java.util.List<User> findAllByOrderByUsernameAsc();
}
