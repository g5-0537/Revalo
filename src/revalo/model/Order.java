package revalo.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** Represents one row from the orders table. */
public class Order {
    private final long id;
    private final String buyerName;
    private final long listingId;
    private final String destinationCity;
    private final BigDecimal distanceKm;
    private final BigDecimal quantityTonnes;
    private final BigDecimal materialCost;
    private final BigDecimal transportCost;
    private final BigDecimal totalCost;
    private final String status;
    private final Timestamp createdAt;

    public Order(long id,String buyerName,long listingId,String destinationCity,BigDecimal distanceKm,BigDecimal quantityTonnes,
                 BigDecimal materialCost,BigDecimal transportCost,BigDecimal totalCost,
                 String status,Timestamp createdAt)
    {
        this.id=id;
        this.buyerName=buyerName;
        this.listingId=listingId;
        this.destinationCity=destinationCity;
        this.distanceKm=distanceKm;
        this.quantityTonnes=quantityTonnes;
        this.materialCost=materialCost;
        this.transportCost=transportCost;
        this.totalCost=totalCost;
        this.status=status;
        this.createdAt=createdAt;
    }
    
    public long getId(){return id;}
    public String getBuyerName(){return buyerName;}
    public long getListingId(){return listingId;}
    public String getDestinationCity(){return destinationCity;}
    public BigDecimal getDistanceKm(){return distanceKm;}
    public BigDecimal getQuantityTonnes(){return quantityTonnes;}
    public BigDecimal getMaterialCost(){return materialCost;}
    public BigDecimal getTransportCost(){return transportCost;}
    public BigDecimal getTotalCost(){return totalCost;}
    public String getStatus(){return status;}
    public Timestamp getCreatedAt(){return createdAt;}
}
