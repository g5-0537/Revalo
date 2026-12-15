package revalo.model;

/** Represents one row from the materials table. */
public class Material {
    private final int id;
    private final String name;
    private final String category;

    public Material(int id,String name,String category)
    {
        this.id=id;
        this.name=name;
        this.category=category;
    }
    public int getId(){return id;}
    public String getName(){return name;}
    public String getCategory(){return category;}
}
