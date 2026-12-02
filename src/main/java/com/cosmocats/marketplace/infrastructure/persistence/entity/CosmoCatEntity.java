package com.cosmocats.marketplace.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cosmo_cat")
@Getter
@Setter
@NoArgsConstructor
public class CosmoCatEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "cosmo_cat_seq")
    @SequenceGenerator(name = "cosmo_cat_seq", sequenceName = "cosmo_cat_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "home_planet", nullable = false, length = 100)
    private String homePlanet;

    @Column(nullable = false, unique = true, length = 254)
    private String email;
}
