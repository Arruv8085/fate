package com.fate.astrology.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegistrationRequest {

    @NotBlank(message = "Поле ввода логина обязательно для заполнения")
    @Size(min = 2, max = 50, message = "Логин должен быть от 2 до 50 символов")
    private String username;

    @NotBlank(message = "Поле ввода почты обязательно для заполнения")
    @Email(message = "Неверный формат электронной почты")
    private String email;

    @NotBlank(message = "Поле ввода пароля обязательно для заполнения")
    @Size(min = 6, message = "Пароль должен быть не короче 6 символов")
    private String password;

    public RegistrationRequest() {}

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
