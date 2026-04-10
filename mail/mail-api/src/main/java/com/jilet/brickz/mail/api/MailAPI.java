package com.jilet.brickz.mail.api;

import com.jilet.brickz.mail.api.dto.MailBasicDTO;
import com.jilet.brickz.mail.api.dto.MailCustomDTO;
import com.jilet.brickz.mail.api.dto.MailTemplateDTO;

public interface MailAPI {

    String MAIL_ENDPOINT_REQUEST_MAPPING = "/internal/mail";
    String BASIC = "/basic";
    String TEMPLATED = "/templated";
    String CUSTOM_HTML = "/custom-html";

    void sendBasic(MailBasicDTO dto);
    void sendTemplated(MailTemplateDTO dto);
    void sendCustom(MailCustomDTO dto);

}
