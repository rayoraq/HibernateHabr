package ru.habr.hibernate.example.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "authors")
@Getter
@Setter
@NoArgsConstructor
public class Author {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, orphanRemoval = true)
    //mappedBy значит что не нужно создавать промежуточную таблицу
    private List<Publication> publications = new ArrayList<>();

    @Column(length = 64, nullable = false)
    private String nickname;

    @Column(length = 64, nullable = false)
    private String name;

    @Column(precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "followers_count")
    private Integer followersCount;

    public void addPublication(Publication publication) {
        this.publications.add(publication);
        publication.setAuthor(this);
    }

    public void removePublication(Publication publication) {
        this.publications.remove(publication);
        publication.setAuthor(null);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Author that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return Author.class.hashCode();
    }
}
