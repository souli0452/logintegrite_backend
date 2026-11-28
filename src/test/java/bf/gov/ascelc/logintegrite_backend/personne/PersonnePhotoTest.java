package bf.gov.ascelc.logintegrite_backend.personne;

import bf.gov.ascelc.logintegrite_backend.common.exception.FichierInvalideException;
import bf.gov.ascelc.logintegrite_backend.common.storage.FichierValidator;
import bf.gov.ascelc.logintegrite_backend.common.storage.StorageService;
import bf.gov.ascelc.logintegrite_backend.personne.entity.Personne;
import bf.gov.ascelc.logintegrite_backend.personne.repository.PersonneRepository;
import bf.gov.ascelc.logintegrite_backend.personne.service.impl.PersonnePhotoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** La photo d'une personne est un fichier déposé comme un autre : image vérifiée d'après son contenu. */
class PersonnePhotoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0};

    private final PersonneRepository repository = mock(PersonneRepository.class);
    private final StorageService stockage = mock(StorageService.class);
    private final PersonnePhotoServiceImpl service =
            new PersonnePhotoServiceImpl(repository, stockage, new FichierValidator());
    private final Personne personne = mock(Personne.class);
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void personneExistante() throws Exception {
        when(repository.findById(id)).thenReturn(Optional.of(personne));
        when(stockage.stocker(any(), any())).thenReturn("/stockage/photo");
    }

    @Test
    void refuseUnePageWebAnnonceeCommeTelle() throws Exception {
        var page = new MockMultipartFile("fichier", "photo.html", "text/html", "<script>alert(1)</script>".getBytes());

        assertThatThrownBy(() -> service.deposer(id, page)).isInstanceOf(FichierInvalideException.class);
        verify(stockage, never()).stocker(any(), any());
    }

    @Test
    void refuseUnePageWebDeguiseeEnImage() throws Exception {
        var faux = new MockMultipartFile("fichier", "photo.png", "image/png", "<script>alert(1)</script>".getBytes());

        assertThatThrownBy(() -> service.deposer(id, faux)).isInstanceOf(FichierInvalideException.class);
        verify(stockage, never()).stocker(any(), any());
    }

    @Test
    void refuseUnDocumentQuiNEstPasUneImage() throws Exception {
        var pdf = new MockMultipartFile("fichier", "photo.pdf", "application/pdf", "%PDF-1.7 x".getBytes());

        assertThatThrownBy(() -> service.deposer(id, pdf))
                .isInstanceOf(FichierInvalideException.class)
                .hasMessageContaining("JPEG");
        verify(stockage, never()).stocker(any(), any());
    }

    @Test
    void enregistreLeTypeDeduitDuContenu_etNonCeluiAnnonce() {
        var image = new MockMultipartFile("fichier", "Portrait.PNG", "text/html", PNG);

        service.deposer(id, image);

        ArgumentCaptor<String> type = ArgumentCaptor.forClass(String.class);
        verify(personne).setPhotoTypeMime(type.capture());
        assertThat(type.getValue()).isEqualTo("image/png");
    }
}
