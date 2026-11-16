package domain;

import java.util.Objects;

/**
 * Represents a user in the social network with a database-generated {@link Long} ID.
 */
public class Utilizator extends Entity<Long> {
    private String gmail;
    private String firstName;
    private String lastName;

    public Utilizator(String gmail, String firstName, String lastName) {
        this.gmail = gmail;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    public String getGmail() {
        return gmail;
    }

    public void setGmail(String gmail) {
        this.gmail = gmail;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    @Override
    public String toString() {
        return "Utilizator{id=" + getId() + ", gmail='" + gmail + "', firstName='" + firstName + "', lastName='" + lastName + "'}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Utilizator that)) return false;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }
}