package ru.habr.hibernate.example.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "publications")
@Getter
@Setter
@NoArgsConstructor
public class Publication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true)
    private Info info;

    @ManyToOne(fetch = FetchType.LAZY) //защищает приложение от лишних запросов
    //при загрузке публикации данные только при publication.getAuthor()
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    @ManyToMany
    @JoinTable(
        name = "publication_categories",
        joinColumns = @JoinColumn(name = "publication_id"),
        inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "reading_time")
    private Integer readingTime;

    @Column(name = "views_count")
    private Integer viewsCount;

    @Column(name = "preview_text", columnDefinition = "TEXT")
    private String previewText;

    public void setInfo(Info info) {
        this.info = info;
        if (info != null) {
            info.setPublication(this);
        }
    }

    public void addCategory(Category category) {
        this.categories.add(category);
        category.getPublications().add(this);
    }

    public void removeCategory(Category category) {
        this.categories.remove(category);
        category.getPublications().remove(this);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Publication that)) return false;
        return id != null && id.equals(that.getId());
    }

    @Override
    public int hashCode() {
        return Publication.class.hashCode();
    }
}
