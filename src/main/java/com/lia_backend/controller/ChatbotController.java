package com.lia_backend.controller;

import com.lia_backend.entity.Agendamento;
import com.lia_backend.entity.Cliente;
import com.lia_backend.entity.Empresa;
import com.lia_backend.entity.Faq;
import com.lia_backend.entity.Servico;
import com.lia_backend.entity.Sessao;
import com.lia_backend.repository.AgendamentoRepository;
import com.lia_backend.repository.ClienteRepository;
import com.lia_backend.repository.EmpresaRepository;
import com.lia_backend.repository.FaqRepository;
import com.lia_backend.repository.ServicoRepository;
import com.lia_backend.repository.SessaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;


@RestController
@RequestMapping("/chatbot")
@CrossOrigin(origins = "http://localhost:4200")
public class ChatbotController {


    @Autowired
    private FaqRepository faqRepository;
    @Autowired
    private EmpresaRepository empresaRepository;
    @Autowired
    private ServicoRepository servicoRepository;
    @Autowired
    private AgendamentoRepository agendamentoRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private SessaoRepository sessaoRepository;

    private static final String API_KEY = "AIzaSyD0Ksjgyyx_pWAWQQ8lDBksHY-z8yUjLPc"; // Substitua pela sua chave real

    @PostMapping("/pergunta/{empresaId}/{sessaoId}")
    public ResponseEntity<String> getResposta(@PathVariable Long empresaId, @PathVariable String sessaoId, @RequestBody String pergunta) {
        String perguntaLimpa = pergunta.replaceAll("^\"|\"$", "");

        System.out.println("--- INÍCIO DA REQUISIÇÃO ---");
        System.out.println("ID da Sessão: " + sessaoId);
        System.out.println("Pergunta bruta recebida: " + pergunta);
        System.out.println("Pergunta limpa (sem aspas): " + perguntaLimpa);


        Optional<Empresa> empresaOpt = empresaRepository.findById(empresaId);
        if (empresaOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Empresa não encontrada.");
        }

        Sessao sessao = getSession(sessaoId);

        if (sessao.getEstadoConversa() != null) {
            System.out.println("Estado da conversa: " + sessao.getEstadoConversa());
            return handleStatefulConversation(perguntaLimpa, sessao, empresaOpt.get());
        }

        ResponseEntity<String> nomeResponse = handleNameMemory(perguntaLimpa, sessao);
        if (nomeResponse != null) {
            System.out.println("Resposta de memória de nome retornada.");
            return nomeResponse;
        }

        if (perguntaLimpa.toLowerCase().contains("agendar") || perguntaLimpa.toLowerCase().contains("marcar")) {
            System.out.println("Intenção de agendamento detectada.");
            return handleAppointmentInitiation(perguntaLimpa, sessao, empresaOpt.get());
        }

        ResponseEntity<String> faqResponse = handleFaqQuery(perguntaLimpa, empresaOpt.get());
        if (faqResponse != null) {
            System.out.println("Resposta de FAQ retornada.");
            return faqResponse;
        }

        System.out.println("Usando Gemini como fallback.");
        String geminiResponse = getGeminiResponse(perguntaLimpa, empresaOpt.get(), sessao.getNomeCliente());
        return ResponseEntity.ok(geminiResponse);
    }

    private Sessao getSession(String sessaoId) {
        return sessaoRepository.findById(sessaoId).orElseGet(() -> {
            Sessao novaSessao = new Sessao();
            novaSessao.setId(sessaoId);
            return sessaoRepository.save(novaSessao);
        });
    }

    private ResponseEntity<String> handleStatefulConversation(String pergunta, Sessao sessao, Empresa empresa) {
        if (sessao.getEstadoConversa().equals("aguardando_nome_cpf")) {
            String nomeCliente = extrairNome(pergunta);
            String cpfCliente = extrairCpf(pergunta);

            if (nomeCliente != null && cpfCliente != null) {
                sessao.setNomeCliente(nomeCliente);
                sessao.setCpfCliente(cpfCliente);
                sessaoRepository.save(sessao);

                // Busca a sessão novamente para garantir que todos os dados foram salvos
                Sessao sessaoAtualizada = sessaoRepository.findById(sessao.getId()).get();

                return concluirAgendamento(empresa, sessaoAtualizada);
            } else {
                return ResponseEntity.ok("Desculpe, não consegui identificar seu nome e CPF. Por favor, me informe novamente. Exemplo: 'Meu nome é João da Silva e meu CPF é 12345678910'.");
            }
        }
        return ResponseEntity.ok("Desculpe, algo deu errado com a sua solicitação anterior. Vamos começar de novo?");
    }

    private ResponseEntity<String> handleNameMemory(String pergunta, Sessao sessao) {
        String nomeSalvo = sessao.getNomeCliente();

        if (pergunta.toLowerCase().contains("meu nome é") || pergunta.toLowerCase().contains("eu sou")) {
            String nomeExtraido = extrairNomeSimples(pergunta);
            if (nomeExtraido != null && !nomeExtraido.isEmpty()) {
                sessao.setNomeCliente(nomeExtraido);
                sessaoRepository.save(sessao);
                return ResponseEntity.ok("É um prazer te conhecer, " + nomeExtraido + "! Como posso te ajudar?");
            }
        }

        if (pergunta.toLowerCase().contains("qual é meu nome") || pergunta.toLowerCase().contains("quem sou eu")) {
            if (nomeSalvo != null && !nomeSalvo.isEmpty()) {
                return ResponseEntity.ok("Seu nome é " + nomeSalvo + ".");
            } else {
                return ResponseEntity.ok("Eu sou a Lia, sua assistente virtual! 😊 Não consigo saber seu nome a menos que você me diga, mas ficaria feliz em saber!");
            }
        }
        return null;
    }

    private ResponseEntity<String> handleAppointmentInitiation(String pergunta, Sessao sessao, Empresa empresa) {
        String servicoStr = extrairServico(pergunta, empresa.getId());
        LocalDateTime dataHora = extrairDataHora(pergunta);

        System.out.println("Resultado de extrairServico: " + servicoStr);
        System.out.println("Resultado de extrairDataHora: " + dataHora);

        if (servicoStr == null || dataHora == null) {
            return ResponseEntity.ok("Para agendar, por favor, me diga o serviço desejado, a data e a hora. Por exemplo: 'Quero agendar um corte de cabelo para 2025-09-08 às 10h'.");
        }

        sessao.setEstadoConversa("aguardando_nome_cpf");
        sessao.setServicoAgendamento(servicoStr);
        sessao.setDataHoraAgendamento(dataHora);
        sessaoRepository.save(sessao);

        if (sessao.getNomeCliente() != null && sessao.getCpfCliente() != null) {
            return concluirAgendamento(empresa, sessao);
        } else {
            return ResponseEntity.ok("Para confirmar, preciso do seu nome e CPF. Poderia me informar, por favor?");
        }
    }

    private ResponseEntity<String> handleFaqQuery(String pergunta, Empresa empresa) {
        List<Faq> faqs = faqRepository.findByEmpresaId(empresa.getId());
        for (Faq faq : faqs) {
            String[] palavrasChave = faq.getPalavrasChave().toLowerCase().split(",");
            for (String palavra : palavrasChave) {
                if (pergunta.toLowerCase().contains(palavra.trim())) {
                    return ResponseEntity.ok(faq.getResposta());
                }
            }
        }
        return null;
    }

    private ResponseEntity<String> concluirAgendamento(Empresa empresa, Sessao sessao) {
        Optional<Servico> servicoOpt = servicoRepository.findByNome(sessao.getServicoAgendamento());
        if (servicoOpt.isEmpty()) {
            return ResponseEntity.ok("Desculpe, o serviço '" + sessao.getServicoAgendamento() + "' não está mais disponível.");
        }

        Cliente cliente = clienteRepository.findByCpf(sessao.getCpfCliente())
                .orElseGet(() -> {
                    Cliente novoCliente = new Cliente();
                    novoCliente.setNome(sessao.getNomeCliente());
                    novoCliente.setCpf(sessao.getCpfCliente());
                    return clienteRepository.save(novoCliente);
                });

        Agendamento agendamento = new Agendamento();
        agendamento.setDataHora(sessao.getDataHoraAgendamento());
        agendamento.setEmpresa(empresa);
        agendamento.setServico(servicoOpt.get());
        agendamento.setCliente(cliente);
        agendamentoRepository.save(agendamento);

        sessao.setEstadoConversa(null);
        sessao.setServicoAgendamento(null);
        sessao.setDataHoraAgendamento(null);
        sessaoRepository.save(sessao);

        return ResponseEntity.ok("Olá, " + sessao.getNomeCliente() + "! Seu agendamento para '" + servicoOpt.get().getNome() + "' em " + sessao.getDataHoraAgendamento() + " foi confirmado! Aguardamos você!");
    }

    private String extrairNome(String pergunta) {
        Pattern p = Pattern.compile("meu nome é (.+?) (?:e|e meu|meu|com|tel)", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(pergunta);
        if (m.find()) {
            return m.group(1).trim();
        }
        return null;
    }

    private String extrairNomeSimples(String pergunta) {
        if (pergunta.toLowerCase().contains("meu nome é")) {
            return pergunta.substring(pergunta.toLowerCase().indexOf("meu nome é") + 11).trim().replaceAll("[^a-zA-ZáàâãéèêíïóôõöúüçñÁÀÂÃÉÈÊÍÏÓÔÕÖÚÜÇÑ ]", "");
        } else if (pergunta.toLowerCase().contains("eu sou")) {
            return pergunta.substring(pergunta.toLowerCase().indexOf("eu sou") + 6).trim().replaceAll("[^a-zA-ZáàâãéèêíïóôõöúüçñÁÀÂÃÉÈÊÍÏÓÔÕÖÚÜÇÑ ]", "");
        }
        return null;
    }

    private String extrairCpf(String pergunta) {
        Pattern p = Pattern.compile("(\\d{11})");
        Matcher m = p.matcher(pergunta);
        if (m.find()) {
            return m.group(1);
        }
        return null;
    }
    private String extrairServico(String pergunta, Long empresaId) {
        List<Servico> servicos = servicoRepository.findByEmpresaId(empresaId);
        String perguntaLowerCase = pergunta.toLowerCase();

        // Troque a lógica de busca para encontrar as palavras-chave do usuário nos nomes dos serviços
        for (Servico servico : servicos) {
            String servicoLowerCase = servico.getNome().toLowerCase();

            // Divida a pergunta em palavras-chave
            String[] palavrasChave = perguntaLowerCase.split(" ");
            for (String palavra : palavrasChave) {
                // Se a palavra-chave tiver mais de 2 letras e o nome do serviço contiver a palavra
                if (palavra.length() > 2 && servicoLowerCase.contains(palavra)) {
                    return servico.getNome();
                }
            }
        }
        return null;
    }

    private LocalDateTime extrairDataHora(String pergunta) {
        Pattern pattern = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})\\s+[aà]s\\s+(\\d{2})\\s*h", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(pergunta);
        if (matcher.find()) {
            String dataStr = matcher.group(1);
            String horaStr = matcher.group(2) + ":00";
            return LocalDateTime.parse(dataStr + "T" + horaStr);
        }
        return null;
    }

    private String getGeminiResponse(String prompt, Empresa empresa, String nomeCliente) {
        String apiUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-05-20:generateContent?key=";
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        String cleanedPrompt = prompt.replace("\"", "'");

        String saudacao = nomeCliente != null ? "Olá, " + nomeCliente + ". " : "";

        String formattedPrompt = String.format(
                "Você é a Lia, uma assistente virtual simpática e prestativa. Responda à pergunta do usuário de forma amigável. %sSe a pergunta for sobre o endereço da empresa, use o endereço: %s. Se for sobre o telefone, use o telefone: %s. Se for sobre o email, use o email: %s. A pergunta do usuário é: %s",
                saudacao,
                empresa.getEndereco(),
                empresa.getTelefone(),
                empresa.getEmail(),
                cleanedPrompt
        );
        String requestBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + formattedPrompt + "\"}]}]}";
        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl + API_KEY, entity, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> candidate = (Map<String, Object>) ((List) response.getBody().get("candidates")).get(0);
                Map<String, Object> content = (Map<String, Object>) candidate.get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
                String text = (String) parts.get(0).get("text");
                return text;
            }
        } catch (Exception e) {
            return "Desculpe, não consegui processar sua solicitação no momento.";
        }
        return "Desculpe, não consegui processar sua solicitação no momento.";
    }
}