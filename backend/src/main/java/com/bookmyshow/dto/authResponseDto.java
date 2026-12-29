package com.bookmyshow.dto;
public class authResponseDto {
    private String token; private String tokenType; private Long userId; private String email; private String role;
    public String getToken(){return token;} public void setToken(String t){this.token=t;}
    public String getTokenType(){return tokenType;} public void setTokenType(String t){this.tokenType=t;}
    public Long getUserId(){return userId;} public void setUserId(Long id){this.userId=id;}
    public String getEmail(){return email;} public void setEmail(String e){this.email=e;}
    public String getRole(){return role;} public void setRole(String r){this.role=r;}
}
