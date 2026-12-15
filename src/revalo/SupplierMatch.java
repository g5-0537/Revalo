package revalo;

import java.math.BigDecimal;

import revalo.model.Listing;

/** A quantity allocated from one supplier and its estimated complete cost. */
public class SupplierMatch implements Comparable<SupplierMatch> {
    private final Listing listing;
    private final BigDecimal tonnes;
    private final BigDecimal transportPerTonne;
    private final BigDecimal distanceKm;
    private final BigDecimal total;

    public SupplierMatch(Listing listing, BigDecimal tonnes, BigDecimal transportPerTonne, BigDecimal distanceKm) {
        this.listing=listing; this.tonnes=tonnes; this.transportPerTonne=transportPerTonne; this.distanceKm=distanceKm;
        this.total=listing.getPrice().add(transportPerTonne).multiply(tonnes);
    }
    public Listing getListing(){return listing;}
    public BigDecimal getTonnes(){return tonnes;}
    public BigDecimal getTransportPerTonne(){return transportPerTonne;}
    public BigDecimal getDistanceKm(){return distanceKm;}
    public BigDecimal getTotal(){return total;}
    @Override public int compareTo(SupplierMatch other){return total.compareTo(other.total);}
}
