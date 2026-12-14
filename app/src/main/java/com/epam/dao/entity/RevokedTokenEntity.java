package com.epam.dao.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class RevokedTokenEntity {
    @Id
    @Column(nullable = false, length = 255)
    private String tokenId;

    @Column(nullable = false)
    private Instant expiresAt;
}
