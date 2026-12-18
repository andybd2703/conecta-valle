package com.conectavalle.backend.publication.service;

import com.conectavalle.backend.category.entity.Category;
import com.conectavalle.backend.category.repository.CategoryRepository;
import com.conectavalle.backend.municipality.entity.Municipality;
import com.conectavalle.backend.municipality.repository.MunicipalityRepository;
import com.conectavalle.backend.publication.dto.CatalogCriteria;
import com.conectavalle.backend.publication.dto.CreatePublicationRequest;
import com.conectavalle.backend.publication.dto.PublicationResponse;
import com.conectavalle.backend.publication.dto.PublicationStatusRequest;
import com.conectavalle.backend.publication.dto.UpdatePublicationRequest;
import com.conectavalle.backend.publication.entity.Publication;
import com.conectavalle.backend.publication.entity.PublicationStatus;
import com.conectavalle.backend.publication.mapper.PublicationMapper;
import com.conectavalle.backend.publication.repository.PublicationRepository;
import com.conectavalle.backend.user.entity.User;
import com.conectavalle.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicationServiceTest {

    @Mock
    private PublicationRepository publicationRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MunicipalityRepository municipalityRepository;

    @Mock
    private UserRepository userRepository;

    private PublicationService publicationService;

    private User owner;
    private Category category;
    private Municipality municipality;

    @BeforeEach
    void setUp() {
        publicationService = new PublicationService(
                publicationRepository,
                categoryRepository,
                municipalityRepository,
                userRepository,
                new PublicationMapper());

        owner = new User();
        ReflectionTestUtils.setField(owner, "id", 10L);
        owner.setFirstName("Laura");
        owner.setLastName("Gómez");
        owner.setEmail("laura@conectavalle.example");
        owner.setPhone("3101234567");
        owner.setWhatsapp("3107654321");
        owner.setActive(true);

        category = new Category();
        category.setId(1L);
        category.setName("Tecnología");
        category.setActive(true);

        municipality = new Municipality();
        municipality.setCode("76001");
        municipality.setName("Santiago de Cali");
        municipality.setActive(true);
    }

    @Test
    void setsPublishedAtOnFirstPublishAndPreservesItWhenResumingFromPaused() {
        Publication publication = samplePublication(PublicationStatus.DRAFT, null, 0L);

        when(userRepository.findByEmailAndActiveTrue(owner.getEmail()))
                .thenReturn(Optional.of(owner));
        when(publicationRepository.findByIdAndOwnerId(100L, owner.getId()))
                .thenReturn(Optional.of(publication));
        when(categoryRepository.findByIdAndActiveTrue(category.getId()))
                .thenReturn(Optional.of(category));
        when(municipalityRepository.findByCodeAndActiveTrue(municipality.getCode()))
                .thenReturn(Optional.of(municipality));
        when(publicationRepository.saveAndFlush(any(Publication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PublicationResponse firstPublish = publicationService.changeStatus(
                owner.getEmail(),
                100L,
                new PublicationStatusRequest(PublicationStatus.PUBLISHED, 0L));

        Instant originalPublishedAt = firstPublish.publishedAt();
        assertThat(originalPublishedAt).isNotNull();
        assertThat(firstPublish.status()).isEqualTo(PublicationStatus.PUBLISHED);

        publicationService.changeStatus(
                owner.getEmail(),
                100L,
                new PublicationStatusRequest(PublicationStatus.PAUSED, 0L));

        assertThat(publication.getStatus()).isEqualTo(PublicationStatus.PAUSED);

        PublicationResponse resumed = publicationService.changeStatus(
                owner.getEmail(),
                100L,
                new PublicationStatusRequest(PublicationStatus.PUBLISHED, 0L));

        assertThat(resumed.status()).isEqualTo(PublicationStatus.PUBLISHED);
        assertThat(resumed.publishedAt()).isEqualTo(originalPublishedAt);
    }

    @Test
    void masksContactInformationInPublicCatalogWhenIncludeContactIsFalse() {
        Publication publication = samplePublication(
                PublicationStatus.PUBLISHED,
                Instant.now(),
                1L);

        when(publicationRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Publication>>any(),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(publication)));

        var page = publicationService.findAllPublic(
                0,
                20,
                CatalogCriteria.parse(null, null, null, null, null, null),
                false);

        assertThat(page.content()).hasSize(1);
        PublicationResponse item = page.content().getFirst();
        assertThat(item.ownerId()).isEqualTo(10L);
        assertThat(item.ownerName()).isEqualTo("Laura");
        assertThat(item.ownerPhone()).isNull();
        assertThat(item.ownerWhatsapp()).isNull();
    }

    @Test
    void exposesContactInPublicDetailOnlyWhenIncludeContactIsTrue() {
        Publication publication = samplePublication(
                PublicationStatus.PUBLISHED,
                Instant.now(),
                1L);

        when(publicationRepository.findByIdAndStatus(100L, PublicationStatus.PUBLISHED))
                .thenReturn(Optional.of(publication));

        PublicationResponse anonymousView = publicationService.findPublicById(100L, false);
        assertThat(anonymousView.ownerPhone()).isNull();
        assertThat(anonymousView.ownerWhatsapp()).isNull();

        PublicationResponse authenticatedView = publicationService.findPublicById(100L, true);
        assertThat(authenticatedView.ownerPhone()).isEqualTo("3101234567");
        assertThat(authenticatedView.ownerWhatsapp()).isEqualTo("3107654321");
    }

    @Test
    void createsAndUpdatesPublicationWithSeparatedDtos() {
        when(userRepository.findByEmailAndActiveTrue(owner.getEmail()))
                .thenReturn(Optional.of(owner));
        when(categoryRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(category));
        when(municipalityRepository.findByCodeAndActiveTrue("76001"))
                .thenReturn(Optional.of(municipality));
        when(publicationRepository.saveAndFlush(any(Publication.class)))
                .thenAnswer(invocation -> {
                    Publication saved = invocation.getArgument(0);
                    if (saved.getId() == null) {
                        ReflectionTestUtils.setField(saved, "id", 200L);
                        saved.setVersion(0L);
                    }
                    return saved;
                });

        PublicationResponse created = publicationService.create(
                owner.getEmail(),
                new CreatePublicationRequest(
                        "  Portátil empresarial  ",
                        "  Equipo en excelente estado con cargador original.  ",
                        new BigDecimal("1800000.00"),
                        1L,
                        "76001"));

        assertThat(created.id()).isEqualTo(200L);
        assertThat(created.title()).isEqualTo("Portátil empresarial");
        assertThat(created.status()).isEqualTo(PublicationStatus.DRAFT);

        Publication existing = samplePublication(PublicationStatus.DRAFT, null, 2L);
        when(publicationRepository.findByIdAndOwnerId(100L, owner.getId()))
                .thenReturn(Optional.of(existing));

        PublicationResponse updated = publicationService.update(
                owner.getEmail(),
                100L,
                new UpdatePublicationRequest(
                        "Portátil actualizado",
                        "Descripción actualizada con más de diez caracteres.",
                        new BigDecimal("1600000.00"),
                        1L,
                        "76001",
                        2L));

        assertThat(updated.title()).isEqualTo("Portátil actualizado");
        assertThat(updated.price()).isEqualByComparingTo("1600000.00");
    }

    private Publication samplePublication(
            PublicationStatus status,
            Instant publishedAt,
            Long version) {

        Publication publication = new Publication();
        ReflectionTestUtils.setField(publication, "id", 100L);
        publication.setOwner(owner);
        publication.setCategory(category);
        publication.setMunicipality(municipality);
        publication.setTitle("Bicicleta todo terreno");
        publication.setDescription("Bicicleta rin 29 en perfecto estado mecánico.");
        publication.setPrice(new BigDecimal("850000.00"));
        publication.setStatus(status);
        publication.setPublishedAt(publishedAt);
        publication.setVersion(version);
        return publication;
    }
}
