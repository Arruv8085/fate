package com.fate.astrology.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginRequest {

    @NotBlank(message = "Поле ввода почты обязательно для заполнения")
    @Email(message = "Неверный формат электронной почты")
    private String email;

    @NotBlank(message = "Поле ввода пароля обязательно для заполнения")
    private String password;

    public LoginRequest() {}

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
