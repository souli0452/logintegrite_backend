package bf.gov.ascelc.logintegrite_backend.personne.service.impl;

import bf.gov.ascelc.logintegrite_backend.common.exception.FichierInvalideException;
import bf.gov.ascelc.logintegrite_backend.common.exception.ResourceNotFoundException;
import bf.gov.ascelc.logintegrite_backend.common.storage.FichierValidator;
import bf.gov.ascelc.logintegrite_backend.common.storage.StorageService;
import bf.gov.ascelc.logintegrite_backend.personne.entity.Personne;
import bf.gov.ascelc.logintegrite_backend.personne.repository.PersonneRepository;
import bf.gov.ascelc.logintegrite_backend.personne.service.PersonnePhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PersonnePhotoServiceImpl implements PersonnePhotoService {

    private final PersonneRepository repository;
    private final StorageService storageService;
    private final FichierValidator validateur;

    private static final Set<String> TYPES_PHOTO = Set.of("image/jpeg", "image/png");

    @Override
    public void deposer(UUID personneId, MultipartFile fichier) {
        Personne personne = trouverOuLever(personneId);
        // Le contenu fait foi : ni le nom ni le type annoncés par le navigateur
        FichierValidator.FichierValide valide = validateur.valider(fichier);
        if (!TYPES_PHOTO.contains(valide.typeMime())) {
            throw new FichierInvalideException("La photo doit etre une image JPEG ou PNG");
        }
        String nomStockage = "photo-" + UUID.randomUUID() + "." + valide.extension();

        String chemin;
        try {
            chemin = storageService.stocker(fichier, nomStockage);
        } catch (IOException e) {
            throw new UncheckedIOException("Echec du stockage de la photo", e);
        }

        personne.setPhotoNomOriginal(valide.nomOriginal());
        personne.setPhotoNomStockage(nomStockage);
        personne.setPhotoCheminStockage(chemin);
        personne.setPhotoTypeMime(valide.typeMime());
        repository.save(personne);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource recuperer(UUID personneId) {
        Personne personne = trouverOuLever(personneId);
        if (personne.getPhotoCheminStockage() == null) {
            throw new ResourceNotFoundException("Photo de la personne", personneId);
        }
        return storageService.recuperer(personne.getPhotoCheminStockage());
    }

    @Override
    @Transactional(readOnly = true)
    public String typeMime(UUID personneId) {
        return trouverOuLever(personneId).getPhotoTypeMime();
    }

    @Override
    public void supprimer(UUID personneId) {
        Personne personne = trouverOuLever(personneId);
        personne.setPhotoNomOriginal(null);
        personne.setPhotoNomStockage(null);
        personne.setPhotoCheminStockage(null);
        personne.setPhotoTypeMime(null);
        repository.save(personne);
    }

    private Personne trouverOuLever(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Personne", id));
    }
}
