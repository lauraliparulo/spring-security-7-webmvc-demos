package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import de.demo.entity.album.AlbumEntity;

public class CoreDomainTest {

    @Test
    void newAlbumEntityShouldHaveNullId() {
        var entity = new AlbumEntity("alice cooper", "thrash", 1989, "hard rock", "alice");

        assertThat(entity.getId()).isNull();
        assertThat(entity.getUsername()).isEqualTo("alice");
        assertThat(entity.getYearOfRelease()).isEqualTo(1989);
    }

    @Test
    void settersShouldMutateState() {
        var entity = new AlbumEntity("alice cooper", "thrash", 1989, "hard rock", "bob");
        var title = "hey stoopid";

        entity.setId(99L);
        entity.setTitle(title);
        entity.setYearOfRelease(1991);
        entity.setUsername("bob");
        entity.setDescription("new desc");

        assertThat(entity.getId()).isEqualTo(99L);
        assertThat(entity.getUsername()).isEqualTo("bob");
        assertThat(entity.getTitle()).isEqualTo(title);
        assertThat(entity.getDescription()).isEqualTo("new desc");
    }
}
