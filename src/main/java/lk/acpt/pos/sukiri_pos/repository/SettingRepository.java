package lk.acpt.pos.sukiri_pos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import lk.acpt.pos.sukiri_pos.entity.Setting;

public interface SettingRepository extends JpaRepository<Setting, Long> {

    Optional<Setting> findFirstByOrderByIdAsc();
}
