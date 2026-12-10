package com.cyberheist.shop;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SetEffectRepository extends JpaRepository<SetEffect, UUID> {

    List<SetEffect> findBySetCodeInOrderBySetCodeAscPiecesRequiredAsc(Collection<String> setCodes);
}
