package revalo.dao;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import revalo.Database;
import revalo.model.Listing;
import revalo.model.Material;

/** Reads and saves listings. */
public class ListingDao {
    private static final String SELECT_LISTINGS="SELECT l.listing_id,l.supplier_name,m.material_id,m.name,m.category,l.quantity_tonnes,l.price_per_tonne,l.supplier_city,l.quality_note FROM listings l JOIN materials m USING(material_id)";

    public void add(Listing listing) throws SQLException {
        String sql="INSERT INTO listings(supplier_name,material_id,quantity_tonnes,price_per_tonne,supplier_city,quality_note) VALUES(?,?,?,?,?,?)";
        try(Connection c=Database.connect();
            PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,listing.getSupplier());
            p.setInt(2,listing.getMaterialId());
            p.setBigDecimal(3,listing.getQuantity());
            p.setBigDecimal(4,listing.getPrice());
            p.setString(5,listing.getCity());
            p.setString(6,listing.getQuality());
            p.executeUpdate();
        }
    }

    public List<Listing> findByMaterial(int materialId) throws SQLException {
        String sql=SELECT_LISTINGS+" WHERE l.material_id=? AND l.available=TRUE AND l.quantity_tonnes>0";
        List<Listing> listings=new ArrayList<>();
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,materialId);
            try(ResultSet r=p.executeQuery()){
                while(r.next())listings.add(readListing(r));
            }
        }
        return listings;
    }

    public List<Listing> findAllAvailable() throws SQLException {
        List<Listing> listings=new ArrayList<>();
        String sql=SELECT_LISTINGS+" WHERE l.available=TRUE AND l.quantity_tonnes>0 ORDER BY m.name";
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            while(r.next())listings.add(readListing(r));
        }
        return listings;
    }

    private Listing readListing(ResultSet r) throws SQLException {
        Material material=new Material(r.getInt("material_id"),r.getString("name"),r.getString("category"));
        return new Listing(
            r.getLong("listing_id"),
            r.getString("supplier_name"),material,
            r.getBigDecimal("quantity_tonnes"),
            r.getBigDecimal("price_per_tonne"),
            r.getString("supplier_city"),
            r.getString("quality_note")
        );
    }
}
