package de.demo.service;

import java.util.List;

import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.ExampleMatcher.StringMatcher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.acls.domain.BasePermission;
import org.springframework.security.acls.domain.ObjectIdentityImpl;
import org.springframework.security.acls.domain.PrincipalSid;
import org.springframework.security.acls.jdbc.JdbcMutableAclService;
import org.springframework.security.acls.model.MutableAcl;
import org.springframework.security.acls.model.ObjectIdentity;
import org.springframework.security.acls.model.Sid;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.AlbumSearchDTO;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.repo.AlbumRepository;
import jakarta.annotation.PostConstruct;

@Service
public class AlbumService {

    private AlbumRepository repository;
    private JdbcMutableAclService aclService;

    public AlbumService(AlbumRepository repository,
            JdbcMutableAclService aclService) {
        this.repository = repository;
        this.aclService = aclService;
    }

    @PostConstruct
    void initDatabase() {
        repository.save(new AlbumEntity("Def Leppard", "Hysteria", 1987, "rock", "admin"));
        repository.save(new AlbumEntity("Poison", "Look what the cat dragged in", 1985, "rock", "admin"));
        repository.save(new AlbumEntity("Kiss", "Revenge", 1991, "rock", "admin"));
    }

    public List<AlbumEntity> getAlbums() {
        return repository.findAll();
    }

    public AlbumEntity create(NewAlbumDTO newAlbum, String username) {

        AlbumEntity saved = repository.saveAndFlush(
                new AlbumEntity(
                        newAlbum.artist(),
                        newAlbum.title(),
                        newAlbum.yearOfRelease(),
                        newAlbum.genre(),
                        username
                )
        );

        createAcl(saved, username);

        return saved;
    }

    public List<AlbumEntity> search(AlbumSearchDTO search) {
        AlbumEntity probe = new AlbumEntity();
        if (StringUtils.hasText(search.value())) {
            probe.setTitle(search.value());
            probe.setArtist(search.value());
            probe.setDescription(search.value());
        }
        Example<AlbumEntity> example = Example.of(probe, //
                ExampleMatcher.matchingAny() //
                        .withIgnoreCase() //
                        .withStringMatcher(StringMatcher.CONTAINING));
        return repository.findAll(example);
    }


@PreAuthorize("hasPermission(#albumId, 'de.demo.entity.album.AlbumEntity', 'DELETE')")
public void delete(Long albumId) {

    repository.findById(albumId)
        .map(a -> {
            repository.delete(a);
            return true;
        })
        .orElseThrow(() -> new RuntimeException("No album at " + albumId));
}



	
@PreAuthorize("hasPermission(#id, 'de.demo.entity.album.AlbumEntity', 'READ')")
public AlbumEntity get(Long id) {
    return repository.findById(id)
        .orElseThrow(() -> new RuntimeException("No album"));
}


@PreAuthorize("hasPermission(#album.id, 'WRITE')")
public AlbumEntity update(AlbumEntity album) {
    return repository.save(album);
}


    private void createAcl(AlbumEntity album, String username) {

        ObjectIdentity oid
                = new ObjectIdentityImpl(AlbumEntity.class, album.getId());

        MutableAcl acl = aclService.createAcl(oid);

        Sid owner = new PrincipalSid(username);
        acl.setOwner(owner);

        // ✅ Owner permissions
        acl.insertAce(0, BasePermission.READ, owner, true);
        acl.insertAce(1, BasePermission.WRITE, owner, true);
        acl.insertAce(2, BasePermission.DELETE, owner, true);

        aclService.updateAcl(acl);
    }

}
