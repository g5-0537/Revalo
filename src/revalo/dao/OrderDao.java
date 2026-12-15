package revalo.dao;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import revalo.Database;
import revalo.SupplierMatch;
import revalo.model.Listing;
import revalo.model.Order;

/** Saves and reads orders. Order placement reserves listing stock in the same transaction. */
public class OrderDao {
    public List<Order> placeOrder(String buyer,String destinationCity,List<SupplierMatch> matches) throws SQLException {
        List<Order> savedOrders=new ArrayList<>();
        try(Connection c=Database.connect()){
            c.setAutoCommit(false);
            try {
                for(SupplierMatch match:matches){
                    Listing listing=match.getListing();
                    BigDecimal unitPrice;
                    try(PreparedStatement lock=c.prepareStatement("SELECT quantity_tonnes,price_per_tonne FROM listings WHERE listing_id=? FOR UPDATE"))
                    {
                        lock.setLong(1,listing.getId());
                        try(ResultSet r=lock.executeQuery())
                        {
                            if(!r.next()||r.getBigDecimal("quantity_tonnes").compareTo(match.getTonnes())<0)
                                throw new SQLException("Stock changed. Search again before ordering.");
                            unitPrice=r.getBigDecimal("price_per_tonne");
                        }
                    }
                    BigDecimal materialCost=unitPrice.multiply(match.getTonnes());
                    BigDecimal transportCost=match.getTransportPerTonne().multiply(match.getTonnes());
                    long orderId;
                    try(PreparedStatement insert=c.prepareStatement("INSERT INTO orders(buyer_name,listing_id,destination_city,distance_km,quantity_tonnes,material_cost,transport_cost,total_cost) VALUES(?,?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                        insert.setString(1,buyer);
                        insert.setLong(2,listing.getId());
                        insert.setString(3,destinationCity);
                        insert.setBigDecimal(4,match.getDistanceKm());
                        insert.setBigDecimal(5,match.getTonnes());
                        insert.setBigDecimal(6,materialCost);
                        insert.setBigDecimal(7,transportCost);
                        insert.setBigDecimal(8,materialCost.add(transportCost));
                        insert.executeUpdate();
                        try(ResultSet keys=insert.getGeneratedKeys()){
                            keys.next();
                            orderId=keys.getLong(1);
                        }
                    }
                    try(PreparedStatement update=c.prepareStatement("UPDATE listings SET available=(quantity_tonnes-?>0),quantity_tonnes=quantity_tonnes-? WHERE listing_id=?"))
                    {
                        update.setBigDecimal(1,match.getTonnes());
                        update.setBigDecimal(2,match.getTonnes());
                        update.setLong(3,listing.getId());
                        update.executeUpdate();
                    }
                    savedOrders.add(new Order(orderId,buyer,listing.getId(),destinationCity,match.getDistanceKm(),match.getTonnes(),materialCost,
                            transportCost,materialCost.add(transportCost),"PENDING",null));
                }
                c.commit();return savedOrders;
            }catch(Exception e){
                c.rollback();
                if(e instanceof SQLException se)throw se;
                throw new SQLException(e);
            }
        }
    }

    public List<Order> findByBuyer(String buyer) throws SQLException {
        List<Order> orders=new ArrayList<>();
        String sql="SELECT order_id,buyer_name,listing_id,destination_city,distance_km,quantity_tonnes,material_cost,transport_cost,total_cost,status,created_at FROM orders WHERE buyer_name=? ORDER BY created_at DESC";
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql))
        {
            p.setString(1,buyer);
            try(ResultSet r=p.executeQuery())
            {
                while(r.next())orders.add(new Order(
                    r.getLong("order_id"),r.getString("buyer_name"),r.getLong("listing_id"),r.getString("destination_city"),
                    r.getBigDecimal("distance_km"),r.getBigDecimal("quantity_tonnes"),
                    r.getBigDecimal("material_cost"),r.getBigDecimal("transport_cost"),r.getBigDecimal("total_cost"),
                    r.getString("status"),r.getTimestamp("created_at")
                ));
            }
        }
        return orders;
    }

    public List<Order> findBySupplier(String supplier) throws SQLException {
        List<Order> orders=new ArrayList<>();
        String sql="SELECT o.order_id,o.buyer_name,o.listing_id,o.destination_city,o.distance_km,o.quantity_tonnes,o.material_cost,o.transport_cost,o.total_cost,o.status,o.created_at FROM orders o JOIN listings l ON l.listing_id=o.listing_id WHERE l.supplier_name=? ORDER BY o.created_at DESC";
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)) {
            p.setString(1,supplier);
            try(ResultSet r=p.executeQuery()) {
                while(r.next())orders.add(readOrder(r));
            }
        }
        return orders;
    }

    public boolean cancelPendingOrder(long orderId,String buyer) throws SQLException {
        try(Connection c=Database.connect()) {
            c.setAutoCommit(false);
            try {
                long listingId;
                BigDecimal quantity;
                String findSql="SELECT listing_id,quantity_tonnes FROM orders WHERE order_id=? AND buyer_name=? AND status='PENDING' FOR UPDATE";
                try(PreparedStatement find=c.prepareStatement(findSql)) {
                    find.setLong(1,orderId);
                    find.setString(2,buyer);
                    try(ResultSet r=find.executeQuery()) {
                        if(!r.next()) {
                            c.rollback();
                            return false;
                        }
                        listingId=r.getLong("listing_id");
                        quantity=r.getBigDecimal("quantity_tonnes");
                    }
                }

                try(PreparedStatement lock=c.prepareStatement("SELECT listing_id FROM listings WHERE listing_id=? FOR UPDATE")) {
                    lock.setLong(1,listingId);
                    try(ResultSet r=lock.executeQuery()) {
                        if(!r.next())throw new SQLException("The listing for this order no longer exists.");
                    }
                }
                try(PreparedStatement restore=c.prepareStatement("UPDATE listings SET quantity_tonnes=quantity_tonnes+?,available=TRUE WHERE listing_id=?")) {
                    restore.setBigDecimal(1,quantity);
                    restore.setLong(2,listingId);
                    restore.executeUpdate();
                }
                try(PreparedStatement cancel=c.prepareStatement("UPDATE orders SET status='CANCELLED' WHERE order_id=? AND buyer_name=? AND status='PENDING'")) {
                    cancel.setLong(1,orderId);
                    cancel.setString(2,buyer);
                    if(cancel.executeUpdate()!=1)throw new SQLException("Order status changed. Refresh the order history and try again.");
                }
                c.commit();
                return true;
            } catch(Exception e) {
                c.rollback();
                if(e instanceof SQLException se)throw se;
                throw new SQLException(e);
            }
        }
    }

    public String advanceStatus(long orderId,String supplier) throws SQLException {
        try(Connection c=Database.connect()) {
            c.setAutoCommit(false);
            try {
                String currentStatus;
                String findSql="SELECT o.status FROM orders o JOIN listings l ON l.listing_id=o.listing_id WHERE o.order_id=? AND l.supplier_name=? FOR UPDATE";
                try(PreparedStatement find=c.prepareStatement(findSql)) {
                    find.setLong(1,orderId);
                    find.setString(2,supplier);
                    try(ResultSet r=find.executeQuery()) {
                        if(!r.next())throw new SQLException("Order not found for this supplier.");
                        currentStatus=r.getString("status");
                    }
                }

                String nextStatus=switch(currentStatus) {
                    case "PENDING" -> "ACCEPTED";
                    case "ACCEPTED" -> "DISPATCHED";
                    case "DISPATCHED" -> "DELIVERED";
                    default -> throw new SQLException("This order is already " + currentStatus + " and cannot be advanced.");
                };
                try(PreparedStatement update=c.prepareStatement("UPDATE orders SET status=? WHERE order_id=? AND status=?")) {
                    update.setString(1,nextStatus);
                    update.setLong(2,orderId);
                    update.setString(3,currentStatus);
                    if(update.executeUpdate()!=1)throw new SQLException("Order status changed. Refresh the order list and try again.");
                }
                c.commit();
                return nextStatus;
            } catch(Exception e) {
                c.rollback();
                if(e instanceof SQLException se)throw se;
                throw new SQLException(e);
            }
        }
    }

    private Order readOrder(ResultSet r) throws SQLException {
        return new Order(
            r.getLong("order_id"),r.getString("buyer_name"),r.getLong("listing_id"),r.getString("destination_city"),
            r.getBigDecimal("distance_km"),r.getBigDecimal("quantity_tonnes"),
            r.getBigDecimal("material_cost"),r.getBigDecimal("transport_cost"),r.getBigDecimal("total_cost"),
            r.getString("status"),r.getTimestamp("created_at")
        );
    }
}
