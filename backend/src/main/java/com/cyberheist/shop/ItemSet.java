package com.cyberheist.shop;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A named gear collection (Phase 9). The code is the natural key: items and
 * threshold rows reference it directly, which keeps set membership readable
 * in the catalogue without a join table nobody queries by surrogate id.
 */
@Entity
@Table(name = "item_sets")
public class ItemSet extends AuditableEntity {

    @Id
    @Column(name = "code", nullable = false, length = 32)
    private String code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "description", nullable = false, length = 500)
    private String description;

    protected ItemSet() {
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
}
