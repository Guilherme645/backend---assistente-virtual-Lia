package com.lia_backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class Sessao {

    @Id
    private String id; // A chave de sessão (ex: um ID único para cada conversa)

    private String nomeCliente;
    private String cpfCliente;
    private String estadoConversa; // Ex: "aguardando_nome_cpf", "agendamento_concluido"

    // Novos campos para armazenar temporariamente os dados do agendamento
    private String servicoAgendamento;
    private LocalDateTime dataHoraAgendamento;

    public Sessao() {
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNomeCliente() {
        return nomeCliente;
    }

    public void setNomeCliente(String nomeCliente) {
        this.nomeCliente = nomeCliente;
    }

    public String getCpfCliente() {
        return cpfCliente;
    }

    public void setCpfCliente(String cpfCliente) {
        this.cpfCliente = cpfCliente;
    }

    public String getEstadoConversa() {
        return estadoConversa;
    }

    public void setEstadoConversa(String estadoConversa) {
        this.estadoConversa = estadoConversa;
    }

    // Novos getters e setters para os dados do agendamento
    public String getServicoAgendamento() {
        return servicoAgendamento;
    }

    public void setServicoAgendamento(String servicoAgendamento) {
        this.servicoAgendamento = servicoAgendamento;
    }

    public LocalDateTime getDataHoraAgendamento() {
        return dataHoraAgendamento;
    }

    public void setDataHoraAgendamento(LocalDateTime dataHoraAgendamento) {
        this.dataHoraAgendamento = dataHoraAgendamento;
    }
}