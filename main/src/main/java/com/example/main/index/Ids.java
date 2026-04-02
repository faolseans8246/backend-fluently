package com.example.main.index;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
@SuperBuilder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public abstract class Ids implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(unique = true, name = "UUID", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "Create_Date")
    @CreationTimestamp
    private Timestamp createDate;

    @Column(name = "Update_Date")
    @UpdateTimestamp
    private Timestamp updateDate;

    @PrePersist
    public void prePersist() {
        if (id == null)
            id = java.util.UUID.randomUUID();
    }
}
