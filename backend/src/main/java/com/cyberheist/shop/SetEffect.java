package com.cyberheist.shop;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * One threshold bonus of a set: equipping at least {@code piecesRequired}
 * pieces of {@code setCode} grants {@code effectValue} of the given type,
 * cumulatively with every lower threshold of the same set.
 */
@Entity
@Table(name = "set_effects")
public class SetEffect extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "set_code", nullable = false, length = 32)
    private String setCode;

    @Column(name = "pieces_required", nullable = false)
    private int piecesRequired;

    @Enumerated(EnumType.STRING)
    @Column(name = "effect_type", nullable = false, length = 32)
    private ItemEffectType effectType;

    @Column(name = "effect_value", nullable = false)
    private int effectValue;

    protected SetEffect() {
    }

    public UUID getId() { return id; }
    public String getSetCode() { return setCode; }
    public int getPiecesRequired() { return piecesRequired; }
    public ItemEffectType getEffectType() { return effectType; }
    public int getEffectValue() { return effectValue; }
}
