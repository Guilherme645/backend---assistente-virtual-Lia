package com.lia_backend.repository;

import com.lia_backend.entity.Servico;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServicoRepository extends JpaRepository<Servico, Long> {
    List<Servico> findByEmpresaId(Long empresaId);
    Optional<Servico> findByNome(String nome);
}
