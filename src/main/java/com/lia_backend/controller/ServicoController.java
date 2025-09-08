package com.lia_backend.controller;

import com.lia_backend.entity.Empresa;
import com.lia_backend.entity.Servico;
import com.lia_backend.repository.EmpresaRepository;
import com.lia_backend.repository.ServicoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/servicos")
public class ServicoController {

    @Autowired
    private ServicoRepository servicoRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @PostMapping
    public ResponseEntity<Servico> createServico(@RequestBody Servico servico) {
        // Verifica se a empresa associada existe
        Optional<Empresa> empresaOpt = empresaRepository.findById(servico.getEmpresa().getId());
        if (empresaOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Servico novoServico = servicoRepository.save(servico);
        return ResponseEntity.ok(novoServico);
    }

    @GetMapping
    public ResponseEntity<List<Servico>> getAllServicos() {
        List<Servico> servicos = servicoRepository.findAll();
        return ResponseEntity.ok(servicos);
    }
}