package com.lia_backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpEntity;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/webhook")
public class WhatsappController {

    @Autowired
    private ChatbotController chatbotController;

    // Tokens e IDs
    private static final String VERIFY_TOKEN = "EAGZCZB4kK70K4BPbkojLFnIFUMKwZAhJiQQR7HuxdEWwpVifxy2rkhOA3YdnRg7iFk4bZA4no9pRxlMuAbV8OCnCxUctzaUYgLfvc1MSiULZAN9ylp2XSDdmBqL8lQZA7SVK9fDWXb7vzrpeUEZAMvuo0RpIjJdqTzPJMunE1ZCm5kNRTJAyqudHykMnOdu4qOcdsL3EY54ZBGyZCLQOZCW5CBBfXmGo1VXh4ZBBy8J4Rg2RBAZDZD";
    private static final String WHATSAPP_ACCESS_TOKEN = "EAGZCZB4kK70K4BPbkojLFnIFUMKwZAhJiQQR7HuxdEWwpVifxy2rkhOA3YdnRg7iFk4bZA4no9pRxlMuAbV8OCnCxUctzaUYgLfvc1MSiULZAN9ylp2XSDdmBqL8lQZA7SVK9fDWXb7vzrpeUEZAMvuo0RpIjJdqTzPJMunE1ZCm5kNRTJAyqudHykMnOdu4qOcdsL3EY54ZBGyZCLQOZCW5CBBfXmGo1VXh4ZBBy8J4Rg2RBAZDZD"; // Use seu token de acesso
    private static final String WHATSAPP_PHONE_NUMBER_ID = "735800192957384"; // O ID do seu NÚMERO DE TELEFONE
    private static final Long EMPRESA_ID = 2L;

    @GetMapping
    public ResponseEntity<String> verifyWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.verify_token") String token,
            @RequestParam("hub.challenge") String challenge) {
        if ("subscribe".equals(mode) && VERIFY_TOKEN.equals(token)) {
            System.out.println("Webhook verificado com sucesso!");
            return ResponseEntity.ok(challenge);
        } else {
            System.out.println("Falha na verificação do Webhook.");
            return ResponseEntity.badRequest().body("Falha na verificação.");
        }
    }

    @PostMapping
    public ResponseEntity<String> handleWhatsappMessage(@RequestBody String payload) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(payload);

            if (rootNode.has("entry") && rootNode.get("entry").get(0).has("changes")) {
                JsonNode changesNode = rootNode.get("entry").get(0).get("changes").get(0);
                JsonNode valueNode = changesNode.get("value");

                if (valueNode.has("messages")) {
                    JsonNode messagesNode = valueNode.get("messages").get(0);

                    if (messagesNode.has("text")) {
                        String fromPhoneNumber = messagesNode.get("from").asText();
                        String messageText = messagesNode.get("text").get("body").asText();

                        System.out.println("Mensagem do WhatsApp recebida de: " + fromPhoneNumber);
                        System.out.println("Texto: " + messageText);

                        String sessaoId = fromPhoneNumber;

                        // Processa a mensagem com o ChatbotController
                        ResponseEntity<String> chatbotResponse = chatbotController.getResposta(
                                EMPRESA_ID,
                                sessaoId,
                                messageText
                        );
                        String responseText = chatbotResponse.getBody();

                        // Envia a resposta de volta para o WhatsApp
                        enviarRespostaWhatsapp(responseText, fromPhoneNumber);

                        return ResponseEntity.ok("Mensagem processada e resposta enviada.");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Erro ao processar mensagem.");
        }
        return ResponseEntity.ok("Mensagem recebida, mas não processada.");
    }

    private void enviarRespostaWhatsapp(String mensagem, String para) {
        String apiUrl = "https://graph.facebook.com/v15.0/735800192957384/messages";

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + WHATSAPP_ACCESS_TOKEN);
        headers.set("Content-Type", "application/json");

        // Usa um Map para construir o JSON de forma segura
        Map<String, Object> textMessage = new java.util.HashMap<>();
        textMessage.put("body", mensagem);

        Map<String, Object> message = new java.util.HashMap<>();
        message.put("messaging_product", "whatsapp");
        message.put("to", para);
        message.put("type", "text");
        message.put("text", textMessage);

        ObjectMapper objectMapper = new ObjectMapper();
        String requestBody;

        try {
            requestBody = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            System.err.println("Erro ao converter Map para JSON.");
            e.printStackTrace();
            return;
        }

        System.out.println("JSON enviado para o WhatsApp: " + requestBody);

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        RestTemplate restTemplate = new RestTemplate();

        try {
            restTemplate.postForEntity(apiUrl, entity, String.class);
            System.out.println("Resposta enviada para o WhatsApp com sucesso.");
        } catch (Exception e) {
            System.err.println("Falha ao enviar resposta para o WhatsApp.");
            e.printStackTrace();
        }
    }
}