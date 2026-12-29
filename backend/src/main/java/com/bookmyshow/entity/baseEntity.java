package com.bookmyshow.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@MappedSuperclass
public abstract class baseEntity {
    @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
    @PrePersist protected void onCreate(){LocalDateTime n=LocalDateTime.now();this.createdAt=n;this.updatedAt=n;}
    @PreUpdate  protected void onUpdate(){this.updatedAt=LocalDateTime.now();}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public LocalDateTime getUpdatedAt(){return updatedAt;}
}
