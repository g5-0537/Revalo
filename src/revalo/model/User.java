package revalo.model;

/** Represents a REVALO account. Passwords are stored as salted PBKDF2 hashes. */
public class User {
    private final long id;
    private final String companyName;
    private final String username;
    private final String email;
    private final String contactNumber;
    private final String location;
    private final String passwordHash;
    private final String passwordSalt;
    private final String role;

    public User(long id, String companyName, String username, String email, String contactNumber,
                String location, String passwordHash, String passwordSalt, String role)
    {
        this.id = id;
        this.companyName = companyName;
        this.username = username;
        this.email = email;
        this.contactNumber = contactNumber;
        this.location = location;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.role = role;
    }

    public long getId() { return id; }
    public String getCompanyName() { return companyName; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getContactNumber() { return contactNumber; }
    public String getLocation() { return location; }
    public String getPasswordHash() { return passwordHash; }
    public String getPasswordSalt() { return passwordSalt; }
    public String getRole() { return role; }
}
