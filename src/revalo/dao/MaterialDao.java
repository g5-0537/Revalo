package revalo.dao;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import revalo.Database;
import revalo.model.Material;

/** Reads material catalog rows. */
public class MaterialDao {
    public List<Material> findAll() throws SQLException {
        List<Material> materials=new ArrayList<>();
        String sql="SELECT material_id,name,category FROM materials ORDER BY material_id";
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            while(r.next())
                materials.add(new Material(
                    r.getInt("material_id"),
                    r.getString("name"),
                    r.getString("category")
                ));
        }
        return materials;
    }

    public Material findById(int id) throws SQLException {
        String sql="SELECT material_id,name,category FROM materials WHERE material_id=?";
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)){
            p.setInt(1,id);
            try(ResultSet r=p.executeQuery()){
                if(r.next())
                    return new Material(
                        r.getInt("material_id"),
                        r.getString("name"),
                        r.getString("category")
                    );
                return null;
            }
        }
    }
}
