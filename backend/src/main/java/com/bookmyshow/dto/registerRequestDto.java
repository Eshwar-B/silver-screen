package com.bookmyshow.dto;
import jakarta.validation.constraints.*;
public class registerRequestDto {
    @NotBlank @Size(max=100) private String name;
    @NotBlank @Email @Size(max=150) private String email;
    @NotBlank @Size(min=6,max=100) private String password;
    public String getName(){return name;} public void setName(String n){this.name=n;}
    public String getEmail(){return email;} public void setEmail(String e){this.email=e;}
    public String getPassword(){return password;} public void setPassword(String p){this.password=p;}
}
