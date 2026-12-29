package com.bookmyshow.dto;
import jakarta.validation.constraints.*;
public class theatreCreateRequestDto {
    @NotBlank @Size(max=150) private String name;
    @NotBlank @Size(max=100) private String city;
    @NotBlank @Size(max=255) private String address;
    public String getName(){return name;} public void setName(String n){this.name=n;}
    public String getCity(){return city;} public void setCity(String c){this.city=c;}
    public String getAddress(){return address;} public void setAddress(String a){this.address=a;}
}
