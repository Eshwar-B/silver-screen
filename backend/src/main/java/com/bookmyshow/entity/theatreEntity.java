package com.bookmyshow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "theatres")
public class theatreEntity extends baseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 100) private String city;
    @Column(nullable = false, length = 255) private String address;
    @Column(nullable = false) private Boolean active = true;

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
