package revalo.model;

import java.math.BigDecimal;

/** Represents one row from the listings table and its related material. */
public class Listing {
    private final long id;
    private final String supplier;
    private final Material material;
    private final BigDecimal quantity;
    private final BigDecimal price;
    private final String city;
    private final String quality;

    public Listing(long id, String supplier, Material material,BigDecimal quantity, BigDecimal price, String city, String quality) 
    {
        this.id=id;
        this.supplier=supplier; 
        this.material=material;
        this.quantity=quantity; 
        this.price=price; 
        this.city=city; 
        this.quality=quality;
    }
    public long getId(){return id;}
    public String getSupplier(){return supplier;}
    public Material getMaterial(){return material;}
    public int getMaterialId(){return material.getId();}
    public BigDecimal getQuantity(){return quantity;}
    public BigDecimal getPrice(){return price;}
    public String getCity(){return city;}
    public String getQuality(){return quality;}
}
