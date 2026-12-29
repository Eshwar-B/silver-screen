package com.bookmyshow.dto;
public class theatreResponseDto {
    private Long id; private String name; private String city; private String address; private Boolean active;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getName(){return name;} public void setName(String n){this.name=n;}
    public String getCity(){return city;} public void setCity(String c){this.city=c;}
    public String getAddress(){return address;} public void setAddress(String a){this.address=a;}
    public Boolean getActive(){return active;} public void setActive(Boolean a){this.active=a;}
}
