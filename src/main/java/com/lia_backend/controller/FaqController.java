package com.lia_backend.controller;

import com.lia_backend.entity.Empresa;
import com.lia_backend.entity.Faq;
import com.lia_backend.repository.EmpresaRepository;
import com.lia_backend.repository.FaqRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.List;

@RestController
@RequestMapping("/faqs")
public class FaqController {

    @Autowired
    private FaqRepository faqRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @PostMapping
    public ResponseEntity<Faq> createFaq(@RequestBody Faq faq) {
        Optional<Empresa> empresaOpt = empresaRepository.findById(faq.getEmpresa().getId());
        if (empresaOpt.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        Faq novaFaq = faqRepository.save(faq);
        return ResponseEntity.ok(novaFaq);
    }

    @GetMapping
    public ResponseEntity<List<Faq>> getAllFaqs() {
        List<Faq> faqs = faqRepository.findAll();
        return ResponseEntity.ok(faqs);
    }
}
