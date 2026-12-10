package com.cyberheist.shop;

import com.cyberheist.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "player_inventory")
public class PlayerInventoryItem extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    protected PlayerInventoryItem() {
    }

    public PlayerInventoryItem(UUID id, UUID userId, UUID itemId) {
        this.id = id;
        this.userId = userId;
        this.itemId = itemId;
        this.quantity = 1;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getItemId() { return itemId; }
    public int getQuantity() { return quantity; }

    /** Adds one unit (buying a stackable consumable again). */
    public void incrementQuantity() {
        this.quantity++;
    }

    /**
     * Consumes one unit.
     *
     * @return units remaining; the caller deletes the row when this reaches 0,
     *         because the quantity CHECK constraint forbids a zero row
     */
    public int decrementQuantity() {
        if (this.quantity <= 0) {
            throw new IllegalStateException("Cannot consume from an empty inventory row");
        }
        return --this.quantity;
    }
}
