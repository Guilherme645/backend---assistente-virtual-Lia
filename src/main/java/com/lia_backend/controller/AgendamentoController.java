package com.lia_backend.controller;

import com.lia_backend.entity.Agendamento;
import com.lia_backend.entity.Cliente;
import com.lia_backend.entity.Empresa;
import com.lia_backend.entity.Servico;
import com.lia_backend.repository.AgendamentoRepository;
import com.lia_backend.repository.ClienteRepository;
import com.lia_backend.repository.EmpresaRepository;
import com.lia_backend.repository.ServicoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/agendamentos")
public class AgendamentoController {

    @Autowired
    private AgendamentoRepository agendamentoRepository;
    @Autowired
    private EmpresaRepository empresaRepository;
    @Autowired
    private ServicoRepository servicoRepository;
    @Autowired
    private ClienteRepository clienteRepository;

    @PostMapping
    public ResponseEntity<Agendamento> createAgendamento(@RequestBody Agendamento agendamento) {
        // Valida se a empresa e o serviço existem
        Optional<Empresa> empresaOpt = empresaRepository.findById(agendamento.getEmpresa().getId());
        if (empresaOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        Optional<Servico> servicoOpt = servicoRepository.findById(agendamento.getServico().getId());
        if (servicoOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        // Lógica para salvar ou encontrar o cliente
        Cliente cliente = agendamento.getCliente();
        Optional<Cliente> clienteOpt = clienteRepository.findByCpf(cliente.getCpf());
        if (clienteOpt.isPresent()) {
            agendamento.setCliente(clienteOpt.get());
        } else {
            Cliente novoCliente = clienteRepository.save(cliente);
            agendamento.setCliente(novoCliente);
        }

        Agendamento novoAgendamento = agendamentoRepository.save(agendamento);
        return ResponseEntity.ok(novoAgendamento);
    }

    @GetMapping
    public ResponseEntity<List<Agendamento>> getAllAgendamentos() {
        List<Agendamento> agendamentos = agendamentoRepository.findAll();
        return ResponseEntity.ok(agendamentos);
    }
}
