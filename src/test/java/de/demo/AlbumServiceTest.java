package de.demo;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Example;
import org.springframework.security.acls.jdbc.JdbcMutableAclService;
import org.springframework.security.acls.model.AccessControlEntry;
import org.springframework.security.acls.model.MutableAcl;
import org.springframework.security.acls.model.ObjectIdentity;

import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.AlbumSearchDTO;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.repo.AlbumRepository;
import de.demo.service.AlbumService;

@ExtendWith(MockitoExtension.class)
@Import(TestConfiguration.class)
public class AlbumServiceTest {

	AlbumService service;

	@Mock
	AlbumRepository repository;

	@Mock
	JdbcMutableAclService aclService;

	@Mock
	MutableAcl acl;

	@Mock
	AccessControlEntry entry;

	@BeforeEach
	@SuppressWarnings("unused")
	void setUp() {
		this.service = new AlbumService(repository, aclService);
	}

	@Test
	void getVideosShouldReturnAll() {
		// given
		AlbumEntity album1 = new AlbumEntity("Oasis", "Def maybe", 1993, "Britpop", null);
		AlbumEntity album2 = new AlbumEntity("Metallica", "Blackalbum", 1990, "metal", null);
		when(repository.findAll()).thenReturn(List.of(album1, album2));

		// when
		List<AlbumEntity> albums = service.getAlbums();

		// then
		assertThat(albums).containsExactly(album1, album2);
	}

	@Test
	void searchShouldReturnASubset() {
		// given
		AlbumEntity album1 = new AlbumEntity("Oasis", "Def maybe", 1993, "Britpop", null);
		AlbumEntity album2 = new AlbumEntity("Metallica", "Blackalbum", 1990, "metal", null);
		when(repository.findAll(org.mockito.ArgumentMatchers.<Example<AlbumEntity>>any()))
				.thenReturn(List.of(album1, album2));

		// when
		List<AlbumEntity> videos = service.search(new AlbumSearchDTO("Oasis"));

		// then
		assertThat(videos).containsExactly(album1,album2);
	}

	@Test
	void creatingANewVideoShouldReturnTheSameData() {
		// given
		AlbumEntity persisted = new AlbumEntity("megadeth", "peace sells", 1986, "metal", "alice");
		persisted.setId(1L);
		given(repository.saveAndFlush(any(AlbumEntity.class))) //
				.willReturn(persisted);
		given(aclService.createAcl(any())).willReturn(acl);

		// when
		AlbumEntity newAlbum = service.create(new NewAlbumDTO("megadeth", "peace sells", 1986, "metal"), "alice");

		// then
//    assertThat(newVideo.getName()).isEqualTo("name");
		assertThat(newAlbum.getArtist()).isEqualTo("megadeth");
		assertThat(newAlbum.getUsername()).isEqualTo("alice");
	}

	@Test
	void deletingAVideoShouldWork() {

		// given
		AlbumEntity persisted = new AlbumEntity("megadeth", "peace sells", 1986, "metal", "alice");
		persisted.setId(1L);
		given(repository.saveAndFlush(any(AlbumEntity.class))) //
				.willReturn(persisted);
		given(aclService.createAcl(any())).willReturn(acl);

		AlbumEntity newAlbum = service.create(new NewAlbumDTO("megadeth", "peace sells", 1986, "metal"), "alice");
		newAlbum.setId(1L);
		when(repository.findById(1L)).thenReturn(Optional.of(newAlbum));

		// when
		service.delete(1L);

		// then
		verify(repository).findById(1L);
		verify(repository).delete(newAlbum);
	}

	@Test
	void sharingAnAlbumShouldInsertAnAceForTheTargetUser() {
		given(aclService.readAclById(any())).willReturn(acl);
		given(acl.getEntries()).willReturn(List.of());

		service.share(42L, "bob", "READ");

		verify(acl).insertAce(0, org.springframework.security.acls.domain.BasePermission.READ,
				new org.springframework.security.acls.domain.PrincipalSid("bob"), true);
		verify(aclService).updateAcl(acl);
	}

	@Test
	void sharingAnAlbumWithUnsupportedPermissionShouldFailFast() {
		assertThatThrownBy(() -> service.share(42L, "bob", "EXECUTE"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Unsupported permission");

		verify(aclService, never()).readAclById(any());
	}

	@Test
	void sharingSameAlbumShouldAllowDifferentUsersWithDifferentPermissions() {
		given(aclService.readAclById(any())).willReturn(acl);
		given(acl.getEntries()).willReturn(List.of()).willReturn(List.of(entry));

		service.share(7L, "bob", "READ");
		service.share(7L, "carol", "WRITE");

		verify(acl).insertAce(0, org.springframework.security.acls.domain.BasePermission.READ,
				new org.springframework.security.acls.domain.PrincipalSid("bob"), true);
		verify(acl).insertAce(1, org.springframework.security.acls.domain.BasePermission.WRITE,
				new org.springframework.security.acls.domain.PrincipalSid("carol"), true);
		verify(aclService, times(2)).updateAcl(acl);
	}

	@Test
	void sharingDifferentAlbumsShouldTargetEachObjectIdentity() {
		given(aclService.readAclById(any())).willReturn(acl);
		given(acl.getEntries()).willReturn(List.of());

		service.share(7L, "bob", "READ");
		service.share(8L, "bob", "READ");

		org.mockito.ArgumentCaptor<ObjectIdentity> captor = org.mockito.ArgumentCaptor.forClass(ObjectIdentity.class);
		verify(aclService, times(2)).readAclById(captor.capture());
		assertThat(captor.getAllValues())
				.extracting(ObjectIdentity::getIdentifier)
				.containsExactly(7L, 8L);
	}
}
