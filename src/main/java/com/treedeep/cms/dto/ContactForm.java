package com.treedeep.cms.dto;

import lombok.Data;

@Data
public class ContactForm {
    String name;
    String company;
    String phone;
    String email;
    String service;
    String message;
}
