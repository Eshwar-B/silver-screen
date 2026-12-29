package com.bookmyshow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class userEntity extends baseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, unique = true, length = 150) private String email;
    @Column(nullable = false, length = 255) private String password;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private userRoleEnum role;
    @Column(name = "is_active", nullable = false) private Boolean isActive = true;

    /** Raised to end every login of this user. */
    @Column(name = "token_version", nullable = false) private int tokenVersion;

    /** True once the owner opened the link sent to this address. */
    @Column(name = "email_confirmed", nullable = false) private boolean emailConfirmed;
    public boolean isEmailConfirmed() { return emailConfirmed; }
    public void setEmailConfirmed(boolean emailConfirmed) { this.emailConfirmed = emailConfirmed; }
    public int getTokenVersion() { return tokenVersion; }
    public void endAllLogins() { tokenVersion++; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public userRoleEnum getRole() { return role; }
    public void setRole(userRoleEnum role) { this.role = role; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
}
