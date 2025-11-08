package com.treedeep.cms.controller;

import com.treedeep.cms.dto.ContactForm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 处理联系表单提交的控制器
 */
@Controller
@RequestMapping("/contact")
@Slf4j
public class ContactController {

    private final JavaMailSender emailSender;

    @Autowired
    public ContactController(JavaMailSender emailSender) {
        this.emailSender = emailSender;
    }

    /**
     * 处理联系表单提交并发送电子邮件
     *
     * @param name               联系人姓名
     * @param email              联系人电子邮件
     * @param phone              联系人电话
     * @param message            联系消息内容
     * @param redirectAttributes 重定向属性
     * @return 重定向至联系页面
     */
    @PostMapping(value = "/submit", consumes = "application/json")
    public String submitContactForm(@RequestBody ContactForm form) {

        try {
            // 创建邮件消息
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom("treedeep@foxmail.com");
            mailMessage.setTo("shushen@treedeep.cn"); // 替换为您的接收邮箱
            mailMessage.setSubject("网站联系表单: 来自 " + form.getName());
            mailMessage.setText("姓名: " + form.getName() + "\n"
                    + "邮箱: " + form.getEmail() + "\n"
                    + "电话: " + form.getPhone() + "\n"
                    + "公司: " + form.getCompany() + "\n"
                    + "服务: " + form.getService() + "\n"
                    + "消息: \n" + form.getMessage());

            // 发送邮件
            emailSender.send(mailMessage);

            log.info("联系表单邮件发送成功");
        } catch (Exception e) {
            log.error("发送联系表单邮件失败", e);
        }

        return """
                {
                "ok":true,
                "message":"感谢您的留言，我们将尽快与您联系！"
                }
                """;
    }
}
