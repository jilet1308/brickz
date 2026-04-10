package com.jilet.brickz.mail.server.controller;

import com.jilet.brickz.mail.api.MailAPI;
import com.jilet.brickz.mail.api.dto.MailBasicDTO;
import com.jilet.brickz.mail.api.dto.MailCustomDTO;
import com.jilet.brickz.mail.api.dto.MailTemplateDTO;
import com.jilet.brickz.mail.server.service.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(MailAPI.MAIL_ENDPOINT_REQUEST_MAPPING)
@RequiredArgsConstructor
public class MailController {

    private final MailService mailService;

    @PostMapping(MailAPI.BASIC)
    public ResponseEntity<Void> sendBasic(@RequestBody MailBasicDTO dto){
        mailService.sendBasic(dto);
        return ResponseEntity.ok().build();
    }

    @PostMapping(MailAPI.TEMPLATED)
    public ResponseEntity<Void> sendTemplated(@RequestBody MailTemplateDTO dto){
        mailService.sendTemplated(dto);
        return ResponseEntity.ok().build();
    }

    @PostMapping(MailAPI.CUSTOM_HTML)
    public ResponseEntity<Void> sendCustom(@RequestBody MailCustomDTO dto){
        mailService.sendCustom(dto);
        return ResponseEntity.ok().build();
    }

}
