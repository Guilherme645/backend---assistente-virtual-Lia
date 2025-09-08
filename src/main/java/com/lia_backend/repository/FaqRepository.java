package com.lia_backend.repository;

import com.lia_backend.entity.Faq;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FaqRepository extends JpaRepository<Faq, Long> {
    List<Faq> findByEmpresaId(Long empresaId);
}
