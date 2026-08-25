package de.demo.service;

import java.util.List;
import java.util.Locale;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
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
import org.springframework.security.acls.model.Permission;
import org.springframework.security.acls.model.Sid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.AlbumSearchDTO;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.repo.AlbumRepository;

@Service
public class AlbumService {

    private final AlbumRepository repository;
    private final JdbcMutableAclService aclService;

    public AlbumService(AlbumRepository repository,
            JdbcMutableAclService aclService) {
        this.repository = repository;
        this.aclService = aclService;
    }

    // Runs after the context is fully initialised, so the ACL tables created by
    // schema.sql (deferred until after Hibernate) already exist.
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    @SuppressWarnings("unused")
    void initDatabase() {
        // Creating an ACL requires an authenticated principal that is allowed to
        // administer ACLs (ROLE_ADMIN, per AclAuthorizationStrategyImpl). There is no
        // security context during startup, so seed the demo data as "admin".
        Authentication previous = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "admin", "n/a",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        try {
            List.of(
                    new AlbumEntity("Def Leppard", "Hysteria", 1987, "rock", "admin"),
                    new AlbumEntity("Poison", "Look what the cat dragged in", 1985, "rock", "admin"),
                    new AlbumEntity("Kiss", "Revenge", 1991, "rock", "admin")
            ).forEach(album -> createAcl(repository.saveAndFlush(album), "admin"));
        } finally {
            SecurityContextHolder.getContext().setAuthentication(previous);
        }
    }

    public List<AlbumEntity> getAlbums() {
        return repository.findAll();
    }

    @Transactional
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


@PreAuthorize("hasPermission(#album.id, 'de.demo.entity.album.AlbumEntity', 'WRITE')")
@Transactional
public AlbumEntity update(AlbumEntity album) {
    return repository.save(album);
}

@PreAuthorize("hasPermission(#albumId, 'de.demo.entity.album.AlbumEntity', 'ADMINISTRATION')")
@Transactional
public void share(Long albumId, String username, String permission) {
    Permission grantedPermission = parsePermission(permission);

    ObjectIdentity oid = new ObjectIdentityImpl(AlbumEntity.class, albumId);
    MutableAcl acl = (MutableAcl) aclService.readAclById(oid);

    Sid recipient = new PrincipalSid(username);
    acl.insertAce(acl.getEntries().size(), grantedPermission, recipient, true);

    aclService.updateAcl(acl);
}

private Permission parsePermission(String permission) {
    String normalized = permission == null ? "" : permission.trim().toUpperCase(Locale.ROOT);
    return switch (normalized) {
        case "READ" -> BasePermission.READ;
        case "WRITE" -> BasePermission.WRITE;
        case "DELETE" -> BasePermission.DELETE;
        case "ADMINISTRATION", "ADMIN" -> BasePermission.ADMINISTRATION;
        default -> throw new IllegalArgumentException("Unsupported permission: " + permission);
    };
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
        acl.insertAce(3, BasePermission.ADMINISTRATION, owner, true);

        aclService.updateAcl(acl);
    }

}
